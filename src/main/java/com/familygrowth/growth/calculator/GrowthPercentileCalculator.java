package com.familygrowth.growth.calculator;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class GrowthPercentileCalculator {
    public BigDecimal percentile(double zScore) {
        double x = Math.abs(zScore);
        double t = 1.0 / (1.0 + 0.2316419 * x);
        double density = 0.3989422804014327 * Math.exp(-x * x / 2.0);
        double polynomial = t * (0.319381530 + t * (-0.356563782 + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429))));
        double cdf = 1.0 - density * polynomial;
        if (zScore < 0) cdf = 1.0 - cdf;
        return BigDecimal.valueOf(Math.max(0, Math.min(100, cdf * 100))).setScale(3, RoundingMode.HALF_UP);
    }
}
