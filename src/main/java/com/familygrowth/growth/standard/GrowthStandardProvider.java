package com.familygrowth.growth.standard;

import com.familygrowth.children.enums.Gender;
import com.familygrowth.growth.calculator.ChildAge;
import com.familygrowth.growth.enums.GrowthMetric;
import com.familygrowth.growth.enums.GrowthStandardCode;

import java.math.BigDecimal;
import java.util.List;

public interface GrowthStandardProvider {
    GrowthStandardCode code();
    GrowthStandardMetadata metadata();
    GrowthAssessment assess(Gender gender, ChildAge age, GrowthMetric metric, BigDecimal value);
    List<GrowthCurvePoint> curve(Gender gender, GrowthMetric metric, int ageFromMonths, int ageToMonths);
}
