package com.familygrowth.activity.dto;

import com.familygrowth.activity.enums.ActivityTargetType;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

/** Source labels are server-owned: parents cannot claim professional or WHO authorship. */
public record ActivityTargetRequest(@NotNull ActivityTargetType targetType,
                                    @NotNull @Min(0) @Max(1440) Integer targetValueMinutes,
                                    @NotNull LocalDate validFrom, LocalDate validTo,
                                    @Size(max = 1000) String remark) {}
