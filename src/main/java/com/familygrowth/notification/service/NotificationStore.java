package com.familygrowth.notification.service;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.time.*;import java.util.*;
@Component @RequiredArgsConstructor
public class NotificationStore {
 public final JdbcTemplate db;
 public List<Map<String,Object>> rows(String sql,Object...args){return db.queryForList(sql,args).stream().map(original->{Map<String,Object> row=new LinkedHashMap<>();original.forEach((key,value)->{StringBuilder name=new StringBuilder();boolean upper=false;for(char c:key.toLowerCase(Locale.ROOT).toCharArray()){if(c=='_'){upper=true;continue;}name.append(upper?Character.toUpperCase(c):c);upper=false;}row.put(name.toString(),value instanceof LocalDateTime dt?dt.toInstant(ZoneOffset.UTC):value instanceof java.sql.Timestamp t?t.toLocalDateTime().toInstant(ZoneOffset.UTC):value instanceof java.sql.Date d?d.toLocalDate():value instanceof java.sql.Time t?t.toLocalTime():value);});return row;}).toList();}
 public Map<String,Object> one(String sql,Object...args){var rows=rows(sql,args);return rows.isEmpty()?null:rows.getFirst();}
 public static Long id(Map<String,Object> r,String key){Object value=r.get(key);return value==null?null:((Number)value).longValue();}
 public static boolean yes(Object value){return Boolean.TRUE.equals(value)||Objects.equals(value,1);}
 // JDBC 4.2 LocalDateTime binds DATETIME without JVM/connection timezone conversion.
 public static LocalDateTime ts(Instant value){return value==null?null:LocalDateTime.ofInstant(value,ZoneOffset.UTC);}
 public static String hash(String value){try{return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
}
