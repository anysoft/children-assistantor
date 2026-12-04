package com.familygrowth.system.apikey.vo;

public record CreatedApiKey(ApiKeyView apiKey, String secret) {
    @Override public String toString() { return "CreatedApiKey[apiKey=" + apiKey + ", secret=[REDACTED]]"; }
}
