package com.familygrowth.growth.standard;

import com.familygrowth.growth.enums.GrowthMetric;

import java.math.BigDecimal;

public record GrowthAssessment(
        GrowthMetric metric,
        BigDecimal zScore,
        BigDecimal percentile,
        String standardVersion,
        String source
) {}
