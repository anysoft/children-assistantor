package com.familygrowth.report.service;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Component;import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.ObjectMapper;
import java.time.*;import java.util.*;
@Component @RequiredArgsConstructor public class ReportStore {
 public final JdbcTemplate db;private final ObjectMapper json;
 public List<Map<String,Object>> rows(String sql,Object...args){return db.queryForList(sql,args).stream().map(r->{Map<String,Object> out=new LinkedHashMap<>();r.forEach((k,v)->{StringBuilder key=new StringBuilder();boolean upper=false;for(char c:k.toLowerCase(Locale.ROOT).toCharArray()){if(c=='_'){upper=true;continue;}key.append(upper?Character.toUpperCase(c):c);upper=false;}out.put(key.toString(),v instanceof java.sql.Date d?d.toLocalDate():v instanceof java.sql.Time t?t.toLocalTime():v instanceof java.sql.Timestamp t?t.toLocalDateTime():v);});return out;}).toList();}
 public Map<String,Object> one(String sql,Object...args){var r=rows(sql,args);return r.isEmpty()?null:r.getFirst();}
 public String json(Object value){return json.writeValueAsString(value);}
 public String canonical(Object value){return json(sort(parse(json(value))));}
 private Object sort(Object value){if(value instanceof Map<?,?> map){Map<String,Object> sorted=new TreeMap<>();map.forEach((k,v)->sorted.put(k.toString(),sort(v)));return sorted;}if(value instanceof List<?> list)return list.stream().map(this::sort).toList();return value;}
 public Object parse(Object value){return json.readValue(value.toString(),Object.class);}
 @SuppressWarnings("unchecked") public Map<String,Object> object(Object value){return (Map<String,Object>)parse(value);}
 public static long id(Map<String,Object> row,String key){return ((Number)row.get(key)).longValue();}
 public static String hash(String s){return com.familygrowth.notification.service.NotificationStore.hash(s);}
 public static LocalDateTime utc(Instant i){return LocalDateTime.ofInstant(i,ZoneOffset.UTC);}
}
