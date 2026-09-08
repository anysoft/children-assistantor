package com.familygrowth.growth.service;

import com.familygrowth.children.enums.Gender;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.growth.calculator.ChildAge;
import com.familygrowth.growth.enums.GrowthMetric;
import com.familygrowth.growth.enums.GrowthStandardCode;
import com.familygrowth.growth.standard.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Service
public class GrowthStandardService {
    private final Map<GrowthStandardCode, GrowthStandardProvider> providers;

    public GrowthStandardService(List<GrowthStandardProvider> providers) {
        EnumMap<GrowthStandardCode, GrowthStandardProvider> mapped = new EnumMap<>(GrowthStandardCode.class);
        providers.forEach(provider -> mapped.put(provider.code(), provider));
        this.providers = Map.copyOf(mapped);
    }

    public List<GrowthStandardMetadata> standards() {
        return providers.values().stream().map(GrowthStandardProvider::metadata).sorted(Comparator.comparing(it -> it.code().name())).toList();
    }

    public GrowthAssessment assess(GrowthStandardCode code, Gender gender, ChildAge age, GrowthMetric metric, BigDecimal value) {
        return provider(code).assess(gender, age, metric, value);
    }

    public List<GrowthCurvePoint> curve(GrowthStandardCode code, Gender gender, GrowthMetric metric, int from, int to) {
        return provider(code).curve(gender, metric, from, to);
    }

    private GrowthStandardProvider provider(GrowthStandardCode code) {
        GrowthStandardProvider provider = providers.get(code);
        if (provider == null) throw new BusinessException("未知 Growth Standard: " + code);
        return provider;
    }
}
