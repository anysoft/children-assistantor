package com.familygrowth.growth.standard;

import com.familygrowth.children.enums.Gender;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.growth.calculator.ChildAge;
import com.familygrowth.growth.enums.GrowthMetric;
import com.familygrowth.growth.enums.GrowthStandardCode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class ChinaGrowthStandardProvider implements GrowthStandardProvider {
    private static final String MESSAGE = "CHINA 标准尚未装载可审计的权威 LMS 数据，请使用 WHO";

    @Override public GrowthStandardCode code() { return GrowthStandardCode.CHINA; }

    @Override
    public GrowthStandardMetadata metadata() {
        return new GrowthStandardMetadata(code(), "中国儿童生长标准", 0, 216, List.of(),
                "待接入国家卫生健康主管部门发布的可机器读取数据集", false, MESSAGE,
                null, null);
    }

    @Override
    public GrowthAssessment assess(Gender gender, ChildAge age, GrowthMetric metric, BigDecimal value) {
        throw new BusinessException(MESSAGE);
    }

    @Override
    public List<GrowthCurvePoint> curve(Gender gender, GrowthMetric metric, int ageFromMonths, int ageToMonths) {
        throw new BusinessException(MESSAGE);
    }
}
