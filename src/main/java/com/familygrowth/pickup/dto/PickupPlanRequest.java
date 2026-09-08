package com.familygrowth.pickup.dto;
import com.familygrowth.pickup.enums.PickupType; import io.swagger.v3.oas.annotations.media.Schema; import jakarta.validation.constraints.*; import java.time.LocalTime;
@Schema(description="接送计划")
public record PickupPlanRequest(@NotNull Long childId, Long courseScheduleId, @NotNull PickupType pickupType,
 @NotBlank @Size(max=255) String pickupLocation, @NotNull LocalTime expectedPickupTime,
 @NotNull @Min(0) @Max(1440) Integer remindBeforeMinutes, @NotNull @Min(0) @Max(1440) Integer gracePeriodMinutes,
 @NotNull Boolean enabled, Long pickupUserId, @Size(max=1000) String remark, @Pattern(regexp="ACTIVE|INACTIVE") String status) {}
