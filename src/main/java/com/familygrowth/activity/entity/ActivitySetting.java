package com.familygrowth.activity.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.activity.enums.*;
import lombok.*;
import java.time.*;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("child_activity_setting")
public class ActivitySetting extends BaseEntity {
    private Long childId;
    private Boolean screenReminderEnabled;
    private Boolean outdoorReminderEnabled;
    private Boolean trendAlertEnabled;
    private Integer screenWarningPercent;
    private LocalTime outdoorRemindTime;
    private LocalDate lastRuleDate;
    private LocalDate lastTaskDate;
}
