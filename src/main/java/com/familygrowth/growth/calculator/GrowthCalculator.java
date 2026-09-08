package com.familygrowth.growth.calculator;

import com.familygrowth.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class GrowthCalculator {
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    public BigDecimal bmi(BigDecimal heightCm, BigDecimal weightKg) {
        if (heightCm == null || heightCm.signum() <= 0) throw new BusinessException("身高必须大于 0");
        if (weightKg == null || weightKg.signum() <= 0) throw new BusinessException("体重必须大于 0");
        BigDecimal heightMeters = heightCm.divide(ONE_HUNDRED, 8, RoundingMode.HALF_UP);
        return weightKg.divide(heightMeters.multiply(heightMeters), 2, RoundingMode.HALF_UP);
    }
}
