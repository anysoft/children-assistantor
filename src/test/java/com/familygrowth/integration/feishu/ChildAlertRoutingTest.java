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
    final ChildCommandBots bots = mock(ChildCommandBots.class);
    final BotCredentials credentials = mock(BotCredentials.class);
    final FeishuNotificationSender sender = new FeishuNotificationSender(client, properties, routes, bots, credentials);

    @Test void acceptsApplicationBotSelectionFromReleasedWebClient() {
        var change = new tools.jackson.databind.ObjectMapper().readValue("""
                {"mode":"APP_BOT","platform":"FEISHU","minimum":"INFO","chatId":"oc_test",
                 "hasWebhook":false,"signed":false}
                """, ChildAlertRoutes.Change.class);
        org.junit.jupiter.api.Assertions.assertEquals("oc_test", change.chatId());
        org.junit.jupiter.api.Assertions.assertFalse(Boolean.TRUE.equals(change.clearSecret()));
    }

    @Test void ownerWebhookOverridesEnabledDeploymentAndHonorsMinimum() {
        var event = new AlertEvent();
        event.setChildId(12L);
        var view = new ChildAlertRoutes.View(ChildAlertRoutes.Mode.WEBHOOK, BotPlatform.LARK,
                AlertLevel.WARNING, true, false, null);
        when(routes.find(12L)).thenReturn(Optional.of(new ChildAlertRoutes.Route(view, "encrypted", null)));
        when(credentials.decrypt("encrypted")).thenReturn("token");
        when(properties.enabled()).thenReturn(true);
        event.setAlertLevel(AlertLevel.NOTICE);
        sender.send(event);
        verifyNoInteractions(client);
        event.setAlertLevel(AlertLevel.WARNING);
        sender.send(event);
        verify(client).sendChildAlert(event, "https://open.larksuite.com/open-apis/bot/v2/hook/token", null);
        verifyNoMoreInteractions(client);
    }

    @Test void usesOnlySelectedChildApplicationAndChat() {
        var event = new AlertEvent();
        event.setChildId(12L);
        event.setAlertLevel(AlertLevel.WARNING);
        var view = new ChildAlertRoutes.View(ChildAlertRoutes.Mode.APP_BOT, BotPlatform.FEISHU,
                AlertLevel.WARNING, false, false, "oc_group");
        when(routes.find(12L)).thenReturn(Optional.of(new ChildAlertRoutes.Route(view, null, null)));
        var bot = mock(ChildCommandBots.Bot.class);
        var appClient = mock(FeishuClient.class);
        when(bots.requireAlertChat(12L, "oc_group")).thenReturn(bot);
        when(bots.client(bot)).thenReturn(appClient);
        sender.send(event);
        verify(appClient).sendAppAlert(event, "oc_group");
        verifyNoInteractions(client);
    }

    @Test void rejectsRemovedChatAndDisabledBot() {
        var service = mock(ChildCommandBots.class, CALLS_REAL_METHODS);
        for (boolean enabled : new boolean[]{true, false}) {
            var view = new ChildCommandBots.View(enabled, BotPlatform.LARK, "cli_test", java.util.List.of("oc_allowed"));
            var bot = new ChildCommandBots.Bot(view, "cipher", "cipher");
            doReturn(bot).when(service).find(12L);
            String chat = enabled ? "oc_removed" : "oc_allowed";
            org.junit.jupiter.api.Assertions.assertThrows(org.springframework.web.server.ResponseStatusException.class,
                    () -> service.requireAlertChat(12L, chat));
        }
    }

    @Test void explicitOffSuppressesDeploymentDefault() {
        var event = new AlertEvent();
        event.setChildId(1L);
        event.setAlertLevel(AlertLevel.CRITICAL);
        when(properties.enabled()).thenReturn(true);
        sender.send(event);
        verify(client).sendAlert(event);
        var view = new ChildAlertRoutes.View(ChildAlertRoutes.Mode.OFF, BotPlatform.FEISHU, AlertLevel.INFO, false, false, null);
        when(routes.find(1L)).thenReturn(Optional.of(new ChildAlertRoutes.Route(view, null, null)));
        sender.send(event);
        verifyNoMoreInteractions(client);
    }
}
