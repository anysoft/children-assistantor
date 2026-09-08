package com.familygrowth.growth.service;
import com.familygrowth.growth.enums.GrowthStandardCode;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
@Data @ConfigurationProperties("growth")
public class GrowthProperties {
 private GrowthStandardCode defaultStandard=GrowthStandardCode.WHO;
 private int minimumIntervalDays=30;
 private Alert alert=new Alert();
 @Data public static class Alert {
  private boolean enabled=true;
  private double bmiLowZ=-2, bmiHighZ=2, heightLowZ=-2, weightLowZ=-2;
  private double heightVelocityLow=4, percentileDropThreshold=20, weightDropFraction=0.05;
  private int minimumTrendDays=90, velocityMinimumDays=150;
 }
}
