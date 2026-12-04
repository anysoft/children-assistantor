package com.familygrowth.sleep.dto;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
public record SleepAwakeningRequest(LocalDateTime awakenedAt, LocalDateTime backToSleepAt,
 @Min(1) @Max(1440) Integer durationMinutes, @Size(max=255) String reason, @Size(max=1000) String remark) {}

