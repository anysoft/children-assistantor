package com.familygrowth.integration.feishu;

import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.notification.NotificationSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FeishuNotificationSender implements NotificationSender {
    private final FeishuClient client;
    private final FeishuProperties properties;
    private final ChildAlertRoutes routes;

    private final ChildCommandBots bots;
    private final BotCredentials credentials;

    public String channel() { return "feishu"; }

    public void send(AlertEvent event) {
        var route = routes.find(event.getChildId()).orElse(null);
        if (route != null) {
            var view = route.view();
            if (view.mode() == ChildAlertRoutes.Mode.OFF || event.getAlertLevel().compareTo(view.minimum()) < 0) return;
            if (view.mode() == ChildAlertRoutes.Mode.APP_BOT) {
                var bot = bots.requireAlertChat(event.getChildId(), view.chatId());
                bots.client(bot).sendAppAlert(event, view.chatId());
                return;
            }
            if (view.mode() == ChildAlertRoutes.Mode.WEBHOOK) {
                client.sendChildAlert(event, view.platform().hookPrefix() + credentials.decrypt(route.encryptedHook()),
                        credentials.decrypt(route.encryptedSecret()));
                return;
            }
        }
        if (properties.enabled()) client.sendAlert(event);
    }
}
