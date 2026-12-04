package com.familygrowth.integration.feishu;

import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.enums.AlertLevel;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;

class ChildAlertRoutingTest {
    final FeishuClient client = mock(FeishuClient.class);
    final FeishuProperties properties = mock(FeishuProperties.class);
    final ChildAlertRoutes routes = mock(ChildAlertRoutes.class);
    final FeishuNotificationSender sender = new FeishuNotificationSender(client, properties, routes);

    @Test void ownerWebhookOverridesEnabledDeploymentAndHonorsMinimum() {
        var event = new AlertEvent();
        event.setChildId(12L);
        var view = new ChildAlertRoutes.View(ChildAlertRoutes.Mode.WEBHOOK, BotPlatform.LARK,
                AlertLevel.WARNING, true, false);
        when(routes.find(12L)).thenReturn(Optional.of(new ChildAlertRoutes.Route(view, "encrypted", null)));
        when(routes.decrypt("encrypted")).thenReturn("token");
        when(properties.enabled()).thenReturn(true);
        event.setAlertLevel(AlertLevel.NOTICE);
        sender.send(event);
        verifyNoInteractions(client);
        event.setAlertLevel(AlertLevel.WARNING);
        sender.send(event);
        verify(client).sendChildAlert(event, "https://open.larksuite.com/open-apis/bot/v2/hook/token", null);
        verifyNoMoreInteractions(client);
    }

    @Test void explicitOffSuppressesDeploymentDefault() {
        var event = new AlertEvent();
        event.setChildId(1L);
        event.setAlertLevel(AlertLevel.CRITICAL);
        when(properties.enabled()).thenReturn(true);
        sender.send(event);
        verify(client).sendAlert(event);
        var view = new ChildAlertRoutes.View(ChildAlertRoutes.Mode.OFF, BotPlatform.FEISHU, AlertLevel.INFO, false, false);
        when(routes.find(1L)).thenReturn(Optional.of(new ChildAlertRoutes.Route(view, null, null)));
        sender.send(event);
        verifyNoMoreInteractions(client);
    }
}
