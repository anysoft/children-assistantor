package com.familygrowth.preventive.service;

import java.math.BigDecimal;
import org.springframework.stereotype.Service;

/** Arithmetic only. Missing cylinder is unknown, not zero; no diagnosis is inferred. */
@Service
public class VisionCalculationService {
    public BigDecimal sphericalEquivalent(BigDecimal sphere, BigDecimal cylinder) {
        return sphere == null || cylinder == null ? null : sphere.add(cylinder.divide(BigDecimal.valueOf(2)));
    }
}
