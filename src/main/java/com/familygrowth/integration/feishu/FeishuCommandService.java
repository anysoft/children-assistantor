package com.familygrowth.integration.feishu;
import com.familygrowth.alert.enums.AlertEventStatus;import com.familygrowth.alert.service.AlertService;import com.familygrowth.pickup.service.PickupService;import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Service;
@Service @RequiredArgsConstructor public class FeishuCommandService {private final AlertService alerts;private final PickupService pickups;
 public String execute(long userId,String raw){String text=raw==null?"":raw.trim();int marker=text.indexOf("/fg");if(marker<0)return null;String[] parts=text.substring(marker+3).trim().split("\\s+");String command=parts.length==0?"help":parts[0].toLowerCase();try{return switch(command){case "help",""->help();case "alerts"->alerts(userId,parts);case "ack"->ack(userId,parts);case "pickup"->pickup(userId,parts);default->"未知命令。\n"+help();};}catch(NumberFormatException e){return "参数必须是数字 ID。\n"+help();}catch(Exception e){return "操作失败："+e.getMessage();}}
 public String executeForChild(long userId,long childId,String raw) {
     String[] parts=raw.strip().split("\\s+");
     if(parts.length==3) {
         try {
             long id=Long.parseLong(parts[2]);
             boolean inScope=switch(parts[1].toLowerCase(java.util.Locale.ROOT)) {
                 case "alerts" -> id==childId;
                 case "ack" -> alerts.get(id).getChildId()==childId;
                 case "pickup" -> pickups.getRecord(id).getChildId()==childId;
                 default -> false;
             };
             if(inScope) return execute(userId,raw);
         } catch(RuntimeException ignored) { }
         return "参数无效或记录不属于当前儿童。";
     }
     return help();
 }
 private String alerts(long userId,String[] p){if(p.length<2)return "用法：/fg alerts <childId>";long childId=Long.parseLong(p[1]);var page=alerts.listChildAs(userId,childId,null,1,5);if(page.records().isEmpty())return "儿童 #"+childId+" 暂无告警。";StringBuilder b=new StringBuilder("儿童 #").append(childId).append(" 最近告警：\n");page.records().forEach(e->b.append("- #").append(e.getId()).append(" [").append(e.getAlertLevel()).append("] ").append(e.getTitle()).append(" (").append(e.getEventStatus()).append(")\n"));return b.toString();}
 private String pickup(long userId,String[] p){if(p.length<2)return "用法：/fg pickup <pickupRecordId>";var r=pickups.confirmAs(userId,Long.parseLong(p[1]));return "已确认接到：接送记录 #"+r.getId()+"，确认时间 "+r.getConfirmedAt();}
 private String ack(long userId,String[] p){if(p.length<2)return "用法：/fg ack <alertId>";var e=alerts.acknowledgeAs(userId,Long.parseLong(p[1]));return "已确认告警 #"+e.getId()+"。";}
 private String help(){return "children-assistantor 机器人命令：\n/fg alerts <childId>  查询最近告警\n/fg ack <alertId>  确认告警\n/fg pickup <pickupRecordId>  确认已接到\n/fg help  查看帮助";}
}
