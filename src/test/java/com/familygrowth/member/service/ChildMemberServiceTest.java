package com.familygrowth.member.service;

import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.children.entity.Child;
import com.familygrowth.common.exception.ForbiddenException;
import com.familygrowth.member.entity.ChildMember;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.enums.ChildMemberRole;
import com.familygrowth.member.enums.RelationType;
import com.familygrowth.member.mapper.ChildMemberMapper;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.user.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.familygrowth.system.security.CurrentUser;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ChildMemberServiceTest {
    @Mock ChildMemberMapper mapper;
    @Mock ChildMapper children;
    @Mock SysUserMapper users;
    @Mock ChildPermissionService permissions;
    @Mock AuditService audit;
    ChildMemberService service;

    @BeforeEach void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new ChildMemberService(mapper, children, users, permissions, audit);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new CurrentUser(10L, "parent", Set.of()), null));
    }

    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test void oneUserCanBindMultipleChildrenWithDifferentRoles() {
        ChildMember first = member(1, 10, ChildMemberRole.CHILD_OWNER);
        ChildMember second = member(2, 10, ChildMemberRole.CHILD_ADMIN); second.setChildId(2L);
        Child c1 = new Child(); c1.setId(1L); c1.setName("大宝");
        Child c2 = new Child(); c2.setId(2L); c2.setName("小宝");
        when(mapper.selectList(any())).thenReturn(List.of(first, second));
        when(children.selectBatchIds(anyCollection())).thenReturn(List.of(c1, c2));
        var result = service.myChildren();
        assertThat(result).hasSize(2);
        assertThat(result).extracting(v -> v.memberRole()).containsExactly(ChildMemberRole.CHILD_OWNER, ChildMemberRole.CHILD_ADMIN);
    }

    @Test void ownerCannotBeDeletedLeavingChildWithoutOwner() {
        ChildMember owner = member(1, 10, ChildMemberRole.CHILD_OWNER);
        when(permissions.require(1, ChildAction.MANAGE_MEMBERS)).thenReturn(owner);
        when(mapper.selectById(1L)).thenReturn(owner);
        assertThatThrownBy(() -> service.delete(1, 1)).isInstanceOf(ForbiddenException.class);
        verify(mapper, never()).deleteById(anyLong());
    }

    @Test void ownerTransferDemotesOldAndPromotesNewInOneServiceOperation() {
        ChildMember owner = member(1, 10, ChildMemberRole.CHILD_OWNER);
        ChildMember admin = member(2, 20, ChildMemberRole.CHILD_ADMIN);
        when(permissions.require(1, ChildAction.TRANSFER_OWNER)).thenReturn(owner);
        when(mapper.selectById(2L)).thenReturn(admin);
        service.transferOwner(1, 2);
        assertThat(owner.getMemberRole()).isEqualTo(ChildMemberRole.CHILD_ADMIN);
        assertThat(admin.getMemberRole()).isEqualTo(ChildMemberRole.CHILD_OWNER);
        assertThat(admin.getIsPrimary()).isTrue();
        verify(mapper).updateById(owner);
        verify(mapper).updateById(admin);
        verify(audit).record(eq("OWNER_TRANSFER"), eq("CHILD_MEMBER"), eq(2L), eq(1L), contains("newOwnerUser=20"));
    }

    private ChildMember member(long id, long userId, ChildMemberRole role) {
        ChildMember member = new ChildMember();
        member.setId(id); member.setChildId(1L); member.setUserId(userId); member.setMemberRole(role);
        member.setRelationType(RelationType.OTHER); member.setIsPrimary(role == ChildMemberRole.CHILD_OWNER); member.setStatus("ACTIVE");
        return member;
    }
}
