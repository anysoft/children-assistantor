package com.familygrowth.integration.feishu;

import com.familygrowth.common.util.SecureTokenUtils;
import com.familygrowth.system.user.service.UserAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
class ChildCommandEvents {
    private final ChildCommandBots bots;
    private final BotCredentials crypto;
    private final FeishuCommandService commands;
    private final UserAccountService users;
    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final org.springframework.transaction.support.TransactionTemplate transactions;

    @PostMapping("/api/v1/integrations/command-bots/{child}/events")
    Map<String,Object> events(@PathVariable long child,@RequestBody JsonNode body) {
        var bot=bots.find(child);
        if(bot==null || !bot.view().enabled()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var header=body.path("header");
        boolean challenge="url_verification".equals(body.path("type").asText());
        String token=(challenge?body:header).path("token").asText("");
        if(!MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),
                crypto.decrypt(bot.tokenCipher()).getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if(challenge) return Map.of("challenge",body.path("challenge").asText());
        var ack=Map.<String,Object>of("code",0);
        var event=body.path("event");
        var message=event.path("message");
        String eventId=header.path("event_id").asText("");
        String messageId=message.path("message_id").asText("");
        String openId=event.path("sender").path("sender_id").path("open_id").asText("");
        if(!bot.view().appId().equals(header.path("app_id").asText()) ||
                !"im.message.receive_v1".equals(header.path("event_type").asText()) ||
                !"user".equals(event.path("sender").path("sender_type").asText()) ||
                !"group".equals(message.path("chat_type").asText()) ||
                !bot.view().chats().contains(message.path("chat_id").asText()) ||
                !"text".equals(message.path("message_type").asText()) ||
                !eventId.matches("[a-zA-Z0-9_-]{1,128}") || !messageId.matches("om_[a-zA-Z0-9_-]{1,120}") ||
                !openId.matches("ou_[a-zA-Z0-9_-]{1,120}")) return ack;
        String text=json.readTree(message.path("content").asText()).path("text").asText()
                .replaceFirst("^(?:\\s*@_user_\\d+\\s*)+", "").strip();
        if(!text.equals("/fg") && !text.startsWith("/fg ")) return ack;
        String reply=transactions.execute(status -> {
            db.queryForObject("SELECT id FROM child WHERE id=? FOR UPDATE",Long.class,child);
            if(!bot.equals(bots.find(child))) return null;
            db.update("DELETE FROM child_command_event WHERE received_at < UTC_TIMESTAMP()-INTERVAL 1 DAY");
            db.update("""
                    INSERT INTO child_command_event(child_id,event_id,received_at) VALUES(?,?,UTC_TIMESTAMP())
                    ON DUPLICATE KEY UPDATE event_id=VALUES(event_id)
                    """,child,eventId);
            var stored=db.queryForMap("SELECT reply_text, delivered FROM child_command_event WHERE child_id=? AND event_id=? FOR UPDATE",child,eventId);
            if(Boolean.TRUE.equals(stored.get("delivered")) || "1".equals(String.valueOf(stored.get("delivered")))) return null;
            if(stored.get("reply_text") instanceof String cached) return cached;
            String result=dispatch(child,openId,text);
            db.update("UPDATE child_command_event SET reply_text=? WHERE child_id=? AND event_id=?",result,child,eventId);
            return result;
        });
        if(reply==null) return ack;
        bots.client(bot).replyText(messageId,reply);
        db.update("UPDATE child_command_event SET delivered=TRUE,reply_text=NULL WHERE child_id=? AND event_id=?",child,eventId);
        return ack;
    }

    private String dispatch(long child,String openId,String text) {
        String[] parts=text.split("\\s+");
        if(parts.length==3 && parts[1].equalsIgnoreCase("bind")) {
            try {
                int updated=db.update("""
                        UPDATE child_command_member SET open_id=?,code_hash=NULL,expires_at=NULL
                        WHERE child_id=? AND code_hash=? AND expires_at>UTC_TIMESTAMP()
                        """,openId,child,SecureTokenUtils.sha256(parts[2]));
                return updated==1?"当前儿童的命令机器人已绑定。":"此码无法绑定当前儿童。请在账号设置中点击「生成此儿童的机器人绑定码」，并在 10 分钟内用新码绑定。";
            } catch(DuplicateKeyException conflict) { return "该机器人身份已绑定其他账号。"; }
        }
        var ids=db.queryForList("SELECT user_id FROM child_command_member WHERE child_id=? AND open_id=?",Long.class,child,openId);
        if(ids.isEmpty()) return "请在账号设置生成当前儿童的机器人绑定码。";
        users.principal(ids.get(0));
        return commands.executeForChild(ids.get(0),child,text);
    }
}
