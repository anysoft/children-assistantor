package com.familygrowth.nutrition.calculator;

import java.math.BigDecimal;

public final class VitaminDUnitConverter {
    private static final BigDecimal IU_PER_UG = new BigDecimal("40");
    private VitaminDUnitConverter() { }
    public static BigDecimal toMicrograms(BigDecimal iu) { return iu.divide(IU_PER_UG, NutritionCalculator.MATH); }
    public static BigDecimal toIu(BigDecimal ug) { return ug.multiply(IU_PER_UG, NutritionCalculator.MATH); }
}
