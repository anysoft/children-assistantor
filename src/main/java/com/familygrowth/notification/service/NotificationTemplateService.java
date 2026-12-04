package com.familygrowth.notification.service;
import com.familygrowth.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.*;import java.util.regex.*;
import static com.familygrowth.notification.domain.NotificationTypes.*;
@Service @RequiredArgsConstructor
public class NotificationTemplateService {
 private final NotificationStore store;
 public record Rendered(String title,String content,int version,Privacy privacy){}
 private static final Set<String> VARIABLES=Set.of("childName","time","taskCount","title","content");
 private static final Pattern TOKEN=Pattern.compile("\\{\\{([A-Za-z][A-Za-z0-9]*)}}");
 public Rendered render(String code,String locale,Map<String,String> variables){var row=store.one("SELECT * FROM notification_template WHERE template_code=? AND locale=? AND enabled=TRUE ORDER BY version DESC LIMIT 1",code,locale);if(row==null)throw new BusinessException("通知模板不存在或已停用");return new Rendered(renderText((String)row.get("titleTemplate"),variables,300),renderText((String)row.get("bodyTemplate"),variables,4000),((Number)row.get("version")).intValue(),Privacy.valueOf((String)row.get("privacyLevel")));}
 public String renderText(String template,Map<String,String> variables,int maximum){var matcher=TOKEN.matcher(template);var output=new StringBuffer();while(matcher.find()){var key=matcher.group(1);if(!VARIABLES.contains(key)||variables==null||!variables.containsKey(key)||variables.get(key)==null)throw new BusinessException("模板变量缺失或不受支持："+key);matcher.appendReplacement(output,Matcher.quoteReplacement(variables.get(key)));}matcher.appendTail(output);if(output.length()>maximum)throw new BusinessException("通知内容过长");return output.toString();}
 public void validate(String text){var matcher=TOKEN.matcher(text);String stripped=matcher.replaceAll("");if(stripped.contains("{{")||stripped.contains("}}"))throw new BusinessException("模板表达式无效");matcher.reset();while(matcher.find())if(!VARIABLES.contains(matcher.group(1)))throw new BusinessException("模板变量不在白名单");}
}
