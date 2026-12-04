package com.familygrowth.notification;
import com.familygrowth.notification.service.QuietHourService;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
class QuietHourServiceTest {
 final QuietHourService service=new QuietHourService();
 @Test void overnightAndEndBoundary(){var now=Instant.parse("2026-09-12T15:00:00Z");assertEquals(Instant.parse("2026-09-12T23:00:00Z"),service.releaseAt(now,ZoneId.of("Asia/Shanghai"),LocalTime.of(22,0),LocalTime.of(7,0)));var end=Instant.parse("2026-09-12T23:00:00Z");assertEquals(end,service.releaseAt(end,ZoneId.of("Asia/Shanghai"),LocalTime.of(22,0),LocalTime.of(7,0)));}
 @Test void dstGapUsesUserZone(){var now=Instant.parse("2026-03-08T06:30:00Z");assertEquals(Instant.parse("2026-03-08T07:30:00Z"),service.releaseAt(now,ZoneId.of("America/New_York"),LocalTime.of(22,0),LocalTime.of(2,30)));}
 @Test void daytimeAndDisabledRange(){var now=Instant.parse("2026-09-12T04:30:00Z");assertEquals(Instant.parse("2026-09-12T06:00:00Z"),service.releaseAt(now,ZoneId.of("Asia/Shanghai"),LocalTime.of(12,0),LocalTime.of(14,0)));assertEquals(now,service.releaseAt(now,ZoneId.of("UTC"),LocalTime.NOON,LocalTime.NOON));}
}
