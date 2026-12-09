package com.familygrowth.integration.feishu;
import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.List;
import org.springframework.util.StringUtils;
@ConfigurationProperties("children-assistantor.feishu")
public record FeishuProperties(boolean enabled,String appId,String appSecret,String verificationToken,
        String webhookUrl,String webhookSecret,String alertImageKey,List<String> alertChatIds,List<String> allowedChatIds) {
    public FeishuProperties { alertChatIds=alertChatIds==null?List.of():List.copyOf(alertChatIds); allowedChatIds=allowedChatIds==null?List.of():List.copyOf(allowedChatIds); }
    public boolean supportsBinding() {
        return enabled && StringUtils.hasText(appId) && StringUtils.hasText(appSecret)
                && StringUtils.hasText(verificationToken) && allowedChatIds.stream().anyMatch(StringUtils::hasText);
    }
}
