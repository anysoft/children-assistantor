package com.familygrowth.notification.service;
import java.time.*;
import org.springframework.stereotype.Service;
/** End boundary is exclusive; DST is resolved by the selected user's zone, not the server. */
@Service public class QuietHourService {
 public Instant releaseAt(Instant now,ZoneId zone,LocalTime start,LocalTime end){
  if(start==null||end==null||start.equals(end))return now;
  var local=now.atZone(zone);var time=local.toLocalTime();boolean overnight=start.isAfter(end);
  boolean quiet=overnight?!time.isBefore(start)||time.isBefore(end):!time.isBefore(start)&&time.isBefore(end);
  if(!quiet)return now;LocalDate day=local.toLocalDate();if(overnight&&!time.isBefore(start))day=day.plusDays(1);
  var target=day.atTime(end).atZone(zone).withLaterOffsetAtOverlap().toInstant();return target.isAfter(now)?target:now;
 }
}
