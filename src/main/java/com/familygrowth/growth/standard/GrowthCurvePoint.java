package com.familygrowth.growth.standard;

import java.math.BigDecimal;

public record GrowthCurvePoint(
        int ageMonth,
        BigDecimal p3,
        BigDecimal p10,
        BigDecimal p25,
        BigDecimal p50,
        BigDecimal p75,
        BigDecimal p90,
        BigDecimal p97
) {}
