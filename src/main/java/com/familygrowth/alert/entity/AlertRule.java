package com.familygrowth.alert.entity;
import com.baomidou.mybatisplus.annotation.TableName;import com.familygrowth.alert.enums.*;import com.familygrowth.common.entity.BaseEntity;import lombok.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("alert_rule") public class AlertRule extends BaseEntity { private Long childId;private AlertType alertType;private SourceType sourceType;private Long sourceId;private TriggerType triggerType;private Integer minutesBefore;private Integer gracePeriodMinutes;private Boolean enabled;private AlertLevel alertLevel;private String remark; }
