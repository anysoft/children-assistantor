package com.familygrowth.integration.feishu;

import com.familygrowth.common.exception.ForbiddenException;
import com.familygrowth.member.entity.ChildMember;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.enums.ChildMemberRole;
import com.familygrowth.member.service.ChildPermissionService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class TestPickupReminderTest {
    private final ChildPermissionService permissions = mock(ChildPermissionService.class);
    private final ChildCommandBots bots = mock(ChildCommandBots.class);
    private final ChildAlertRoutes routes = mock(ChildAlertRoutes.class);
    private final ChildAlertRouteController controller = new ChildAlertRouteController(permissions, routes, bots);
    private final ChildAlertRouteController.TestReminder request = new ChildAlertRouteController.TestReminder("oc_selected");

    private void role(ChildMemberRole role) {
        var member = new ChildMember();
        member.setMemberRole(role);
        when(permissions.require(12L, ChildAction.MANAGE_ALERT)).thenReturn(member);
    }

    @Test void ownerTestsSelectedChatWithoutSavingRoute() {
        role(ChildMemberRole.CHILD_OWNER);
        var bot = mock(ChildCommandBots.Bot.class);
        var client = mock(FeishuClient.class);
        when(bots.requireAlertChat(12L, "oc_selected")).thenReturn(bot);
        when(bots.client(bot)).thenReturn(client);
        controller.test(12L, request);
        verify(client).sendTestPickupReminder(12L, "oc_selected");
        verifyNoInteractions(routes);
    }

    @Test void childAdminCannotSendTestMessage() {
        role(ChildMemberRole.CHILD_ADMIN);
        assertThrows(ForbiddenException.class, () -> controller.test(12L, request));
        verifyNoInteractions(routes, bots);
    }
}
