package com.familygrowth.activity.service;

import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Data @Validated @ConfigurationProperties("children-assistantor.activity.rules")
public class ActivityRuleProperties {
    private boolean enabled=true;
    @Min(2) @Max(7) private int minValidDays=5;
    @Min(2) @Max(7) private int persistentScreenDays=3;
    @DecimalMin("0.1") @DecimalMax("0.99") private double lowTargetRatio=0.75;
    @Min(1) private int imbalanceMinutes=90;
    @Min(1) @Max(14) private int imbalanceMinWeekdaySamples=5;
    @Min(1) @Max(8) private int imbalanceMinWeekendSamples=2;
}
