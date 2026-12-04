package com.familygrowth.integration.feishu;

import com.familygrowth.alert.enums.AlertLevel;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
class ChildAlertRoutes {
    enum Mode { DEFAULT, OFF, WEBHOOK }

    record Change(@NotNull Mode mode, @NotNull BotPlatform platform, @NotNull AlertLevel minimum,
                  @Size(max=512) String webhook, @Size(max=256) String secret, boolean clearSecret) {}
    record View(Mode mode, BotPlatform platform, AlertLevel minimum, boolean hasWebhook, boolean signed) {}
    record Route(View view, String encryptedHook, String encryptedSecret) {}

    private final JdbcTemplate db;
    private final TextEncryptor cipher;

    ChildAlertRoutes(JdbcTemplate db, @Value("${children-assistantor.feishu.settings-key:${children-assistantor.auth.jwt-secret}}") String key) {
        this.db = db;
        this.cipher = Encryptors.delux(key, "6368696c642d67726f75702d626f7473");
    }

    Optional<Route> find(long childId) {
        return db.query("SELECT * FROM child_alert_route WHERE child_id=?", (row, index) -> {
            String hook = row.getString("hook_cipher");
            String secret = row.getString("secret_cipher");
            return new Route(new View(Mode.valueOf(row.getString("delivery_mode")),
                    BotPlatform.valueOf(row.getString("platform")), AlertLevel.valueOf(row.getString("minimum_level")),
                    hook != null, secret != null), hook, secret);
        }, childId).stream().findFirst();
    }

    View view(long childId) {
        return find(childId).map(Route::view).orElse(new View(Mode.DEFAULT, BotPlatform.FEISHU, AlertLevel.INFO, false, false));
    }

    String decrypt(String ciphertext) {
        return ciphertext == null ? null : cipher.decrypt(ciphertext);
    }

    @org.springframework.transaction.annotation.Transactional
    public void save(long childId, Change change) {
        db.queryForObject("SELECT id FROM child WHERE id=? FOR UPDATE", Long.class, childId);
        Route old = find(childId).orElse(null);
        boolean samePlatform = old != null && old.view.platform == change.platform;
        String hook = samePlatform ? old.encryptedHook : null;
        String secret = samePlatform && !change.clearSecret ? old.encryptedSecret : null;
        if (change.webhook != null && !change.webhook.isBlank()) {
            String input = change.webhook.strip();
            String prefix = change.platform.hookPrefix();
            String token = input.startsWith(prefix) ? input.substring(prefix.length()) : input;
            if (!token.matches("[a-zA-Z0-9_-]{1,128}"))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Webhook 与所选平台不匹配");
            hook = cipher.encrypt(token);
        }
        if (change.secret != null && !change.secret.isBlank()) secret = cipher.encrypt(change.secret.strip());
        if (change.mode == Mode.WEBHOOK && hook == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请填写群机器人的 Webhook");
        db.update("""
                INSERT INTO child_alert_route(child_id, delivery_mode, platform, minimum_level, hook_cipher, secret_cipher)
                VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE delivery_mode=VALUES(delivery_mode),
                platform=VALUES(platform), minimum_level=VALUES(minimum_level), hook_cipher=VALUES(hook_cipher),
                secret_cipher=VALUES(secret_cipher)
                """, childId, change.mode.name(), change.platform.name(), change.minimum.name(), hook, secret);
    }
}
