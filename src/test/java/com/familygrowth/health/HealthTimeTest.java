package com.familygrowth.health;

import com.familygrowth.children.entity.Child;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.health.service.HealthTimeService;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class HealthTimeTest {
    private final ChildTimeService time=mock(ChildTimeService.class);
    private final ChildMapper children=mock(ChildMapper.class);
    private final HealthTimeService service=new HealthTimeService(time,children,Clock.fixed(Instant.parse("2026-09-08T17:00:00Z"),ZoneOffset.UTC));
    HealthTimeTest(){var child=new Child();child.setBirthday(LocalDate.of(2019,1,1));when(children.selectById(1L)).thenReturn(child);when(time.zone(1L)).thenReturn(ZoneId.of("Asia/Shanghai"));}
    @Test void childMidnightNotServerDateDeterminesDefaultTime(){var point=service.point(1,null,null);assertThat(point.date()).isEqualTo(LocalDate.of(2026,9,9));assertThat(point.local()).isEqualTo(LocalDateTime.of(2026,9,9,1,0));assertThat(point.utc()).isEqualTo(LocalDateTime.of(2026,9,8,17,0));}
    @Test void savedZoneIsRetained(){var point=service.point(1,LocalDateTime.of(2026,9,8,10,0),"UTC");assertThat(point.utc()).isEqualTo(point.local());assertThat(point.timezone()).isEqualTo("UTC");}
    @Test void dstGapAndOverlapAreRejected(){assertThatThrownBy(()->service.point(1,LocalDateTime.of(2026,3,8,2,30),"America/New_York")).hasMessageContaining("夏令时");assertThatThrownBy(()->service.point(1,LocalDateTime.of(2025,11,2,1,30),"America/New_York")).hasMessageContaining("夏令时");}
    @Test void futureAndPrebirthAreRejected(){assertThatThrownBy(()->service.point(1,LocalDateTime.of(2026,9,9,2,0),null)).hasMessageContaining("未来");assertThatThrownBy(()->service.date(1,LocalDate.of(2018,12,31),null)).hasMessageContaining("出生");}
}
