package com.familygrowth.report.config;
import lombok.Data;import org.springframework.stereotype.Component;import org.springframework.boot.context.properties.ConfigurationProperties;
@Data @Component @ConfigurationProperties(prefix="reports") public class ReportConfig {
 private boolean enabled=true;private int maxAttempts=3,leaseSeconds=900,batchSize=10,maxRangeDays=366;private double goodCoverage=80,partialCoverage=50,lowCoverage=20;private String fontPath="";
}
