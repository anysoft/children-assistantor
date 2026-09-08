package com.familygrowth.nutrition.service;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
@Data @Component @ConfigurationProperties("children-assistantor.nutrition")
public class NutritionProperties {
    private int minimumValidDays=5;
    private BigDecimal minimumCoverage=new BigDecimal("80");
    private BigDecimal lowCompletionPercent=new BigDecimal("80");
    private boolean alertsEnabled=true;
}
