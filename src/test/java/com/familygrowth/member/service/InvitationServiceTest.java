package com.familygrowth.member.service;

import com.familygrowth.children.entity.Child;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.common.exception.DataConflictException;
import com.familygrowth.member.dto.InvitationCreateRequest;
import com.familygrowth.member.entity.ChildMember;
import com.familygrowth.member.entity.ChildMemberInvitation;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.enums.ChildMemberRole;
import com.familygrowth.member.enums.InvitationStatus;
import com.familygrowth.member.enums.RelationType;
import com.familygrowth.member.mapper.ChildMemberInvitationMapper;
import com.familygrowth.member.mapper.ChildMemberMapper;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.CurrentUser;
import com.familygrowth.system.user.entity.SysUser;
import com.familygrowth.system.user.mapper.SysUserMapper;
import com.familygrowth.system.user.service.UserAccountService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class InvitationServiceTest {
    @Mock ChildMemberInvitationMapper invitations;
    @Mock ChildMemberMapper members;
    @Mock ChildPermissionService permissions;
    @Mock UserAccountService accounts;
    @Mock SysUserMapper users;
    @Mock ChildMapper children;
    @Mock AuditService audit;
    InvitationService service;
    ChildMember operator;
    SysUser inviter;
    Child child;

    @BeforeEach void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new InvitationService(invitations, members, permissions, accounts, users, children, audit);
        ReflectionTestUtils.setField(service, "webBaseUrl", "https://family.example");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new CurrentUser(20L, "invitee", Set.of()), null));
        operator = member(1L, 10L, ChildMemberRole.CHILD_OWNER);
        inviter = user(10L, "owner"); child = new Child(); child.setId(100L); child.setName("大宝");
        when(users.selectById(10L)).thenReturn(inviter); when(children.selectById(100L)).thenReturn(child);
    }

    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test void generatesOneTimeRawInvitationLink() {
        when(permissions.require(100L, ChildAction.MANAGE_MEMBERS)).thenReturn(operator);
        when(accounts.findByLogin("new@example.com")).thenReturn(null);
        when(invitations.insert(any(ChildMemberInvitation.class))).thenAnswer(call -> { ((ChildMemberInvitation) call.getArgument(0)).setId(9L); return 1; });
        var result = service.create(100L, request("new@example.com"));
        assertThat(result.inviteUrl()).startsWith("https://family.example/invite/");
        var captured = org.mockito.ArgumentCaptor.forClass(ChildMemberInvitation.class); verify(invitations).insert(captured.capture());
        assertThat(captured.getValue().getInviteTokenHash()).hasSize(64);
        assertThat(captured.getValue().getInviteEmail()).isEqualTo("new@example.com");
    }

    @Test void acceptsInvitationAndRejectsRepeatedAcceptance() {
        ChildMemberInvitation invitation = pending();
        when(invitations.selectOne(any())).thenReturn(invitation);
        when(permissions.find(20L, 100L)).thenReturn(null);
        SysUser invitee = user(20L, "invitee"); when(accounts.get(20L)).thenReturn(invitee);
        when(members.insert(any(ChildMember.class))).thenAnswer(call -> { ((ChildMember) call.getArgument(0)).setId(55L); return 1; });
        var accepted = service.accept("abcdefghijklmnopqrstuvwxyz123456");
        assertThat(accepted.status()).isEqualTo(InvitationStatus.ACCEPTED);
        verify(members).insert(argThat((ChildMember m) -> m.getUserId().equals(20L) && m.getMemberRole() == ChildMemberRole.GUARDIAN));
        assertThatThrownBy(() -> service.accept("abcdefghijklmnopqrstuvwxyz123456")).isInstanceOf(DataConflictException.class);
    }

    @Test void expiredInvitationCannotBeAccepted() {
        ChildMemberInvitation invitation = pending(); invitation.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(invitations.selectOne(any())).thenReturn(invitation);
        assertThatThrownBy(() -> service.accept("abcdefghijklmnopqrstuvwxyz123456")).isInstanceOf(DataConflictException.class);
        assertThat(invitation.getInviteStatus()).isEqualTo(InvitationStatus.EXPIRED);
        verify(members, never()).insert(any(ChildMember.class));
    }

    @Test void inviterCanCancelPendingInvitation() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new CurrentUser(10L, "owner", Set.of()), null));
        ChildMemberInvitation invitation = pending();
        when(invitations.selectOne(any())).thenReturn(invitation);
        var result = service.cancel("abcdefghijklmnopqrstuvwxyz123456");
        assertThat(result.status()).isEqualTo(InvitationStatus.CANCELLED);
        verify(invitations).updateById(invitation);
    }

    private InvitationCreateRequest request(String invitee) {
        return new InvitationCreateRequest(RelationType.MOTHER, ChildMemberRole.GUARDIAN, invitee, 72);
    }

    private ChildMemberInvitation pending() {
        ChildMemberInvitation value = new ChildMemberInvitation(); value.setId(9L); value.setChildId(100L);
        value.setInviterUserId(10L); value.setRelationType(RelationType.MOTHER); value.setMemberRole(ChildMemberRole.GUARDIAN);
        value.setInviteStatus(InvitationStatus.PENDING); value.setExpiresAt(LocalDateTime.now().plusHours(1));
        return value;
    }

    private ChildMember member(long id, long userId, ChildMemberRole role) {
        ChildMember value = new ChildMember(); value.setId(id); value.setChildId(100L); value.setUserId(userId);
        value.setMemberRole(role); value.setStatus("ACTIVE"); return value;
    }

    private SysUser user(long id, String username) {
        SysUser value = new SysUser(); value.setId(id); value.setUsername(username); value.setNickname(username);
        value.setStatus("ACTIVE"); return value;
    }
}
