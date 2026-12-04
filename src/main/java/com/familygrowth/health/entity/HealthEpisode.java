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
@TableName("child_health_episode")
public class HealthEpisode extends BaseEntity {
    private Long childId;
    private Long primarySymptomId;
    private HealthEpisodeType episodeType;
    private String title;
    private String timezone;
    private String reportedDiagnosisText;
    private String remark;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private LocalDateTime startUtc;
    private LocalDateTime endUtc;
    private HealthEpisodeStatus episodeStatus;
    private DiagnosisSource diagnosisSource;
    private HealthSeverity severityLevel;
    private Boolean requiresMedicalFollowup;
}
