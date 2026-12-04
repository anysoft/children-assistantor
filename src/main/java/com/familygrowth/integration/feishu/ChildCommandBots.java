package com.familygrowth.integration.feishu;

import com.familygrowth.common.util.SecureTokenUtils;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.enums.ChildMemberRole;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
class ChildCommandBots {
    record Change(boolean enabled, @NotNull BotPlatform platform,
                  @NotNull @Pattern(regexp="cli_[A-Za-z0-9_-]{1,96}") String appId,
                  @Size(max=256) String secret, @Size(max=256) String token,
                  @NotEmpty @Size(max=64) List<@NotNull @Pattern(regexp="oc_[a-zA-Z0-9_-]{1,100}") String> chats) {}
    record View(boolean enabled, BotPlatform platform, String appId, List<String> chats) {}
    record Bot(View view, String secretCipher, String tokenCipher) {}

    private final JdbcTemplate db;
    private final BotCredentials crypto;
    private final org.springframework.web.client.RestClient.Builder http;
    private final tools.jackson.databind.ObjectMapper json;

    Bot requireAlertChat(long child, String chatId) {
        Bot bot = find(child);
        if (bot == null || !bot.view.enabled || chatId == null || !bot.view.chats.contains(chatId))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择已启用应用机器人的授权群");
        return bot;
    }

    FeishuClient client(Bot bot) {
        var credentials = new FeishuProperties(true, bot.view.appId, crypto.decrypt(bot.secretCipher),
                null, null, null, null, List.of(), List.of());
        return new FeishuClient(credentials, http.clone(), json, bot.view.platform);
    }
    private final ChildPermissionService permissions;

    void owner(long child) {
        if (permissions.require(child,ChildAction.MANAGE_ALERT).getMemberRole()!=ChildMemberRole.CHILD_OWNER)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    Bot find(long child) {
        return db.query("SELECT * FROM child_command_bot WHERE child_id=?", (r,i) ->
                new Bot(new View(r.getBoolean("enabled"), BotPlatform.valueOf(r.getString("platform")),
                        r.getString("app_id"), List.of(r.getString("chat_ids").split(","))),
                        r.getString("secret_cipher"), r.getString("token_cipher")),child).stream().findFirst().orElse(null);
    }

    @Transactional
    public View save(long child, Change change) {
        db.queryForObject("SELECT id FROM child WHERE id=? FOR UPDATE",Long.class,child);
        owner(child);
        Bot previous=find(child);
        boolean same=previous!=null && previous.view.platform==change.platform && previous.view.appId.equals(change.appId);
        String secret=credential(change.secret,same?previous.secretCipher:null);
        String token=credential(change.token,same?previous.tokenCipher:null);
        if (!same && previous!=null) db.update("DELETE FROM child_command_member WHERE child_id=?",child);
        db.update("""
                INSERT INTO child_command_bot(child_id,enabled,platform,app_id,secret_cipher,token_cipher,chat_ids)
                VALUES(?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE enabled=VALUES(enabled),platform=VALUES(platform),
                app_id=VALUES(app_id),secret_cipher=VALUES(secret_cipher),token_cipher=VALUES(token_cipher),chat_ids=VALUES(chat_ids)
                """,child,change.enabled,change.platform.name(),change.appId,secret,token,String.join(",",change.chats));
        if (previous != null) {
            db.update("UPDATE child_alert_route SET app_chat_id=NULL WHERE child_id=? AND delivery_mode='APP_BOT' AND (? OR FIND_IN_SET(BINARY app_chat_id,?)=0)",
                    child, !same, String.join(",",change.chats));
        }
        return find(child).view;
    }

    private String credential(String value,String saved) {
        if(value!=null && !value.isBlank()) return crypto.encrypt(value.strip());
        if(saved==null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请填写 App Secret 和 Verification Token");
        return saved;
    }

    @Transactional
    public String issue(long child,long user) {
        db.queryForObject("SELECT id FROM child WHERE id=? FOR UPDATE",Long.class,child);
        permissions.require(user,child,ChildAction.VIEW_PROFILE);
        Bot bot=find(child);
        if(bot==null || !bot.view.enabled) throw new ResponseStatusException(HttpStatus.CONFLICT,"此儿童的命令机器人尚未启用");
        String code=SecureTokenUtils.random().substring(0,20);
        db.update("""
                INSERT INTO child_command_member(child_id,user_id,code_hash,expires_at) VALUES(?,?,?,UTC_TIMESTAMP()+INTERVAL 10 MINUTE)
                ON DUPLICATE KEY UPDATE code_hash=VALUES(code_hash),expires_at=VALUES(expires_at)
                """,child,user,SecureTokenUtils.sha256(code));
        return "/fg bind "+code;
    }
}
