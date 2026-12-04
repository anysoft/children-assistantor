package com.familygrowth.sleep.service;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.*;
import lombok.Data;
@Data @Validated @ConfigurationProperties("children-assistantor.sleep.rules")
public class SleepRuleProperties {
 private boolean enabled=true;
 @Min(2) @Max(7) private int minValidDays=5;
 @Min(2) @Max(7) private int repeatedDays=3;
 @Min(1) private int lateToleranceMinutes=30;
 @Min(1) private int irregularityMinutes=60;
 @Min(1) private int latencyMinutes=30;
 @Min(1) private int frequentAwakeningCount=3;
}

