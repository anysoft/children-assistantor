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
@TableName("child_symptom_observation")
public class SymptomObservation extends BaseEntity {
    private Long symptomRecordId;
    private Long childId;
    private String timezone;
    private String note;
    private LocalDateTime observedAt;
    private LocalDateTime observedUtc;
    private HealthSeverity severityLevel;
    private SymptomStatus symptomStatus;
    private BigDecimal frequencyValue;
}
