package com.familygrowth.integration.feishu;

import java.time.LocalDateTime;

public record FeishuBindCodeView(String code, LocalDateTime expiresAt, String instruction) {}
