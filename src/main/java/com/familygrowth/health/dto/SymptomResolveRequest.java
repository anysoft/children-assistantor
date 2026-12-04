package com.familygrowth.health.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public record SymptomResolveRequest(@NotNull LocalDateTime resolvedAt,@Size(max=2000) String note) {}
