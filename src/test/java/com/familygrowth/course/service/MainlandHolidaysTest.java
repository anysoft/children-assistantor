package com.familygrowth.course.service;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import static org.assertj.core.api.Assertions.*;

class MainlandHolidaysTest {
    @Test void bundledCalendarHandlesOfflineStartup(@TempDir Path directory) throws Exception {
        var calendar = new MainlandHolidays(directory.toString());
        calendar.load();
        assertThat(calendar.contains(LocalDate.of(2026, 10, 1))).isTrue();
        assertThat(calendar.contains(LocalDate.of(2026, 12, 4))).isFalse();
    }

    @Test void endDateIsExclusive() {
        var dates = MainlandHolidays.parse("""
                BEGIN:VCALENDAR
                BEGIN:VEVENT
                DTSTART;VALUE=DATE:20260101
                DTEND;VALUE=DATE:20260103
                END:VEVENT
                END:VCALENDAR
                """);
        assertThat(dates).containsExactlyInAnyOrder(LocalDate.of(2026,1,1), LocalDate.of(2026,1,2));
    }
}
