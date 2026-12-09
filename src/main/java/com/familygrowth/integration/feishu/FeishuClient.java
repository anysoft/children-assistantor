package com.familygrowth.integration.feishu;
import tools.jackson.databind.*;import tools.jackson.databind.node.*;import com.familygrowth.alert.entity.AlertEvent;import lombok.extern.slf4j.Slf4j;import org.springframework.http.*;import org.springframework.stereotype.Component;import org.springframework.util.StringUtils;import org.springframework.web.client.RestClient;
import javax.crypto.Mac;import javax.crypto.spec.SecretKeySpec;import java.nio.charset.StandardCharsets;import java.time.Instant;import java.util.*;
@Slf4j @Component public class FeishuClient {
 private final FeishuProperties p;private final RestClient http;private final ObjectMapper json;private volatile String token;private volatile long tokenExpiresAt;
 public FeishuClient(FeishuProperties p,RestClient.Builder builder,ObjectMapper json,@org.springframework.beans.factory.annotation.Value("${FEISHU_PLATFORM:FEISHU}") BotPlatform platform){this.p=p;this.http=builder.baseUrl(platform.origin).build();this.json=json;}
 public void sendAlert(AlertEvent event){ObjectNode card=alertCard(event,p.alertImageKey());if(StringUtils.hasText(p.webhookUrl()))sendWebhook(card,p.webhookUrl(),p.webhookSecret());for(String chatId:p.alertChatIds())if(StringUtils.hasText(chatId))sendToChat(chatId,"interactive",write(card));}
 public void replyText(String messageId,String text){postAuthorized("/open-apis/im/v1/messages/"+messageId+"/reply",Map.of("msg_type","text","content",write(Map.of("text",text))));}
 public void sendToChat(String chatId,String msgType,String content){postAuthorized("/open-apis/im/v1/messages?receive_id_type=chat_id",Map.of("receive_id",chatId,"msg_type",msgType,"content",content));}
 void sendAppAlert(AlertEvent event, String chatId) {
     sendToChat(chatId, "interactive", write(alertCard(event,null)));
 }
 void sendTestPickupReminder(long childId, String chatId) {
     AlertEvent sample = new AlertEvent();
     sample.setChildId(childId);
     sample.setAlertLevel(com.familygrowth.alert.enums.AlertLevel.NOTICE);
     sample.setAlertType(com.familygrowth.alert.enums.AlertType.PICKUP_REMINDER);
     sample.setTitle("【测试】接送提醒");
     sample.setScheduledAt(java.time.LocalDateTime.now().withNano(0));
     sample.setContent("这是群告警设置的测试消息，无需接送或确认。");
     sendAppAlert(sample, chatId);
 }
 void sendChildAlert(AlertEvent event, String url, String secret) {
     sendWebhook(alertCard(event,null), url, secret);
 }
 private void sendWebhook(ObjectNode card,String url,String secret){Map<String,Object> payload=new LinkedHashMap<>();payload.put("msg_type","interactive");payload.put("card",card);if(StringUtils.hasText(secret)){long ts=Instant.now().getEpochSecond();payload.put("timestamp",String.valueOf(ts));payload.put("sign",sign(ts,secret));}try {
     JsonNode result = RestClient.create().post().uri(url).contentType(MediaType.APPLICATION_JSON).body(payload).retrieve().body(JsonNode.class);
     if (result == null || result.path("code").asInt(result.path("StatusCode").asInt(-1)) != 0)
         throw new IllegalStateException("群机器人拒绝了告警");
 } catch (org.springframework.web.client.RestClientException failure) {
     throw new IllegalStateException("群机器人请求失败");
 }}
 private void postAuthorized(String uri,Object body){JsonNode response=http.post().uri(uri).header(HttpHeaders.AUTHORIZATION,"Bearer "+tenantToken()).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
     if (response == null || response.path("code").asInt(-1) != 0)
         throw new IllegalStateException("机器人消息未被平台接受");
 }
 private synchronized String tenantToken(){long now=Instant.now().getEpochSecond();if(token!=null&&now<tokenExpiresAt)return token;if(!StringUtils.hasText(p.appId())||!StringUtils.hasText(p.appSecret()))throw new IllegalStateException("飞书 appId/appSecret 未配置");JsonNode response=http.post().uri("/open-apis/auth/v3/tenant_access_token/internal").contentType(MediaType.APPLICATION_JSON).body(Map.of("app_id",p.appId(),"app_secret",p.appSecret())).retrieve().body(JsonNode.class);if(response==null||response.path("code").asInt()!=0)throw new IllegalStateException("获取飞书 tenant_access_token 失败: "+response);token=response.path("tenant_access_token").asText();tokenExpiresAt=now+Math.max(60,response.path("expire").asLong(7200)-120);return token;}
 private ObjectNode alertCard(AlertEvent e,String imageKey){ObjectNode card=json.createObjectNode();card.putObject("config").put("wide_screen_mode",true);ObjectNode header=card.putObject("header");header.putObject("title").put("tag","plain_text").put("content",e.getTitle());header.put("template",switch(e.getAlertLevel()){case CRITICAL->"red";case WARNING->"orange";case NOTICE->"yellow";default->"blue";});ArrayNode elements=card.putArray("elements");elements.addObject().put("tag","markdown").put("content","**儿童 ID：** "+e.getChildId()+"\n**告警类型：** "+e.getAlertType()+"\n**计划时间：** "+e.getScheduledAt()+"\n\n"+e.getContent());if(StringUtils.hasText(imageKey))elements.addObject().put("tag","img").put("img_key",imageKey).putObject("alt").put("tag","plain_text").put("content","家庭成长告警配图");elements.addObject().put("tag","note").putArray("elements").addObject().put("tag","plain_text").put("content",(e.getId()==null?"测试提醒":"告警事件 #"+e.getId())+" · children-assistantor");return card;}
 private String write(Object value){try{return json.writeValueAsString(value);}catch(Exception e){throw new IllegalStateException("飞书消息序列化失败",e);}}
 private String sign(long timestamp,String secret){try{String key=timestamp+"\n"+secret;Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));return Base64.getEncoder().encodeToString(mac.doFinal(new byte[0]));}catch(Exception e){throw new IllegalStateException("飞书签名失败",e);}}
}
