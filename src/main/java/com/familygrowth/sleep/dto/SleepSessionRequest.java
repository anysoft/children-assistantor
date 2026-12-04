package com.familygrowth.sleep.dto;
import com.familygrowth.sleep.enums.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
public record SleepSessionRequest(
 @NotNull SleepType sleepType, @NotNull LocalDateTime sleepOnsetAt, @NotNull LocalDateTime wakeUpAt,
 LocalDateTime bedTime, LocalDateTime sleepAttemptAt, LocalDateTime outOfBedAt,
 SleepQuality sleepQuality, FallAsleepDifficulty fallAsleepDifficulty, WakeMood wakeMood,
 Observation nightmare, Observation snoring, @Size(max=2000) String remark) {}

