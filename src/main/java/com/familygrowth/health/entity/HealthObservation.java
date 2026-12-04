package com.familygrowth.health.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.health.enums.*;
import com.familygrowth.daily.enums.DailyLevel;
import com.familygrowth.daily.enums.StoolStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper=true)
@TableName("child_health_observation")
public class HealthObservation extends BaseEntity {
    private Long childId;
    private Long healthEpisodeId;
    private LocalDate observationDate;
    private String timezone;
    private String hydrationNote;
    private String remark;
    private LocalDateTime observedAt;
    private LocalDateTime observedUtc;
    private DailyLevel appetiteLevel;
    private DailyLevel energyLevel;
    private DailyLevel moodLevel;
    private HealthSeverity sleepImpactLevel;
    private HealthSeverity activityImpactLevel;
}
