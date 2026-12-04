package com.familygrowth.member.service;

import com.familygrowth.common.exception.ForbiddenException;
import com.familygrowth.member.entity.ChildMember;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.enums.ChildMemberRole;
import com.familygrowth.member.mapper.ChildMemberMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class ChildPermissionServiceTest {
    @Mock ChildMemberMapper mapper;
    ChildPermissionService service;

    @BeforeEach void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new ChildPermissionService(mapper);
    }

    @Test void ownerCanDoEverything() {
        for (ChildAction action : ChildAction.values()) assertThat(service.can(ChildMemberRole.CHILD_OWNER, action)).isTrue();
    }

    @Test void vaccinationHealthDataIsRestrictedToCaregivers() {
        for (ChildMemberRole role : ChildMemberRole.values()) {
            boolean allowed = role == ChildMemberRole.CHILD_OWNER
                    || role == ChildMemberRole.CHILD_ADMIN || role == ChildMemberRole.GUARDIAN;
            assertThat(service.can(role, ChildAction.VIEW_VACCINE)).as("%s read", role).isEqualTo(allowed);
            assertThat(service.can(role, ChildAction.MANAGE_VACCINE)).as("%s write", role).isEqualTo(allowed);
        }
        when(mapper.selectOne(any())).thenReturn(null);
        assertThatThrownBy(() -> service.require(10L, 200L, ChildAction.VIEW_VACCINE))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.require(10L, 200L, ChildAction.MANAGE_VACCINE))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test void everyPreventiveDomainUsesTheSameCaregiverBoundary() {
        for (ChildMemberRole role : ChildMemberRole.values()) {
            boolean allowed=role==ChildMemberRole.CHILD_OWNER||role==ChildMemberRole.CHILD_ADMIN||role==ChildMemberRole.GUARDIAN;
            for(var action:new ChildAction[]{ChildAction.VIEW_VISION,ChildAction.MANAGE_VISION,
                    ChildAction.VIEW_DENTAL,ChildAction.MANAGE_DENTAL,ChildAction.VIEW_PHYSICAL_EXAM,ChildAction.MANAGE_PHYSICAL_EXAM})
                assertThat(service.can(role,action)).as("%s %s",role,action).isEqualTo(allowed);
        }
    }

    @Test void guardianCannotManageMembersAndViewerCannotModifyCourse() {
        assertThat(service.can(ChildMemberRole.GUARDIAN, ChildAction.MANAGE_MEMBERS)).isFalse();
        assertThat(service.can(ChildMemberRole.VIEWER, ChildAction.MANAGE_COURSE)).isFalse();
        assertThat(service.can(ChildMemberRole.GUARDIAN, ChildAction.ACK_ALERT)).isTrue();
        assertThat(service.can(ChildMemberRole.VIEWER, ChildAction.ACK_ALERT)).isFalse();
    }

    @Test void dailyPermissionMatrixMatchesFamilyRoles() {
        assertThat(service.can(ChildMemberRole.CHILD_ADMIN, ChildAction.MANAGE_DAILY)).isTrue();
        assertThat(service.can(ChildMemberRole.GUARDIAN, ChildAction.MANAGE_DAILY)).isTrue();
        assertThat(service.can(ChildMemberRole.VIEWER, ChildAction.VIEW_DAILY)).isTrue();
        assertThat(service.can(ChildMemberRole.VIEWER, ChildAction.MANAGE_DAILY)).isFalse();
        assertThat(service.can(ChildMemberRole.PICKUP_ONLY, ChildAction.VIEW_DAILY)).isFalse();
    }

    @Test void pickupOnlySeesOnlyCourseAndPickup() {
        assertThat(service.can(ChildMemberRole.PICKUP_ONLY, ChildAction.VIEW_COURSE)).isTrue();
        assertThat(service.can(ChildMemberRole.PICKUP_ONLY, ChildAction.CONFIRM_PICKUP)).isTrue();
        assertThat(service.can(ChildMemberRole.PICKUP_ONLY, ChildAction.VIEW_PROFILE)).isFalse();
        assertThat(service.can(ChildMemberRole.PICKUP_ONLY, ChildAction.VIEW_ALERT)).isFalse();
        assertThat(service.can(ChildMemberRole.PICKUP_ONLY, ChildAction.VIEW_DAILY)).isFalse();
        assertThat(service.can(ChildMemberRole.PICKUP_ONLY, ChildAction.VIEW_TIMELINE)).isTrue();
    }

    @Test void userCannotAccessAnotherUsersChild() {
        when(mapper.selectOne(any())).thenReturn(null);
        assertThatThrownBy(() -> service.require(10L, 200L, ChildAction.VIEW_PROFILE))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test void inactiveMembershipIsRejected() {
        ChildMember member = member(ChildMemberRole.CHILD_OWNER);
        member.setStatus("DISABLED");
        when(mapper.selectOne(any())).thenReturn(member);
        assertThatThrownBy(() -> service.require(10L, 200L, ChildAction.VIEW_PROFILE))
                .isInstanceOf(ForbiddenException.class);
    }

    private ChildMember member(ChildMemberRole role) {
        ChildMember member = new ChildMember();
        member.setUserId(10L); member.setChildId(200L); member.setMemberRole(role); member.setStatus("ACTIVE");
        return member;
    }
}
