package com.familygrowth.integration.feishu;

public enum BotPlatform {
    FEISHU("https://open.feishu.cn"),
    LARK("https://open.larksuite.com");

    public final String origin;

    BotPlatform(String origin) {
        this.origin = origin;
    }

    public String hookPrefix() {
        return origin + "/open-apis/bot/v2/hook/";
    }
}
