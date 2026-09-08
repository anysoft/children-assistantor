package com.familygrowth.alert.dto;
import com.familygrowth.alert.enums.*;import io.swagger.v3.oas.annotations.media.Schema;import jakarta.validation.constraints.*;
@Schema(description="通用告警规则") public record AlertRuleRequest(Long childId,@NotNull AlertType alertType,@NotNull SourceType sourceType,Long sourceId,
 @NotNull TriggerType triggerType,@Min(0) Integer minutesBefore,@Min(0) Integer gracePeriodMinutes,@NotNull Boolean enabled,
 @NotNull AlertLevel alertLevel,@Size(max=1000) String remark,@Pattern(regexp="ACTIVE|INACTIVE") String status) {}
