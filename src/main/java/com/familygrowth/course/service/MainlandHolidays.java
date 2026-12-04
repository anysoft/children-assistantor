package com.familygrowth.course.service;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Component
@Slf4j
public class MainlandHolidays {
    private static final URI FEED = URI.create("https://www.shuyz.com/githubfiles/china-holiday-calender/master/holidayCal-HO.ics");
    private final Path cache;
    private volatile Set<LocalDate> days = Set.of();

    public MainlandHolidays(@Value("${MEDICAL_STORAGE_ROOT:./data/private-health}") String storage) {
        cache = Path.of(storage, "calendar", "mainland-holidays.ics");
    }

    @PostConstruct
    void load() throws IOException {
        try (var in = new ClassPathResource("calendar/mainland-holidays.ics").getInputStream()) {
            days = parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        }
        if (Files.exists(cache)) {
            try { days = parse(Files.readString(cache)); }
            catch (Exception e) { log.warn("Cannot load holiday calendar cache", e); }
        }
    }

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT24H")
    public void refresh() {
        try {
            var request = HttpRequest.newBuilder(FEED).timeout(Duration.ofSeconds(20)).GET().build();
            try (var client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()) {
                var response = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode());
                var updated = parse(response.body());
                Files.createDirectories(cache.getParent());
                var temporary = Files.createTempFile(cache.getParent(), "holidays-", ".tmp");
                try {
                    Files.writeString(temporary, response.body());
                    Files.move(temporary, cache, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    days = updated;
                } finally { Files.deleteIfExists(temporary); }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) { log.warn("Holiday refresh failed, keeping previous dates", e); }
    }

    public boolean contains(LocalDate date) { return date != null && days.contains(date); }

    static Set<LocalDate> parse(String ics) {
        if (!ics.strip().startsWith("BEGIN:VCALENDAR") || !ics.strip().endsWith("END:VCALENDAR"))
            throw new IllegalArgumentException("Incomplete holiday calendar");
        Set<LocalDate> dates = new HashSet<>();
        boolean event = false;
        LocalDate start = null, end = null;
        for (String line : ics.lines().toList()) {
            if (line.equals("BEGIN:VEVENT")) {
                if (event) throw new IllegalArgumentException("Nested event");
                event = true;
                start = end = null;
            } else if (event && line.startsWith("DTSTART;VALUE=DATE:")) {
                start = LocalDate.parse(line.substring(line.indexOf(':') + 1), DateTimeFormatter.BASIC_ISO_DATE);
            } else if (event && line.startsWith("DTEND;VALUE=DATE:")) {
                end = LocalDate.parse(line.substring(line.indexOf(':') + 1), DateTimeFormatter.BASIC_ISO_DATE);
            } else if (line.equals("END:VEVENT")) {
                if (!event || start == null || end == null || !end.isAfter(start) || end.isAfter(start.plusYears(1)))
                    throw new IllegalArgumentException("Invalid holiday date range");
                start.datesUntil(end).forEach(dates::add);
                event = false;
            }
        }
        if (event || dates.isEmpty()) throw new IllegalArgumentException("Missing holiday events");
        return Set.copyOf(dates);
    }
}
