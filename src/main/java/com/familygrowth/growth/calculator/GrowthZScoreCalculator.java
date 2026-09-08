package com.familygrowth.growth.calculator;

import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.growth.standard.GrowthReference;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class GrowthZScoreCalculator {
    public BigDecimal zScore(BigDecimal value, GrowthReference reference) {
        if (value == null || value.signum() <= 0) throw new BusinessException("生长指标值必须大于 0");
        double ratio = value.doubleValue() / reference.m();
        double z = Math.abs(reference.l()) < 1e-12
                ? Math.log(ratio) / reference.s()
                : (Math.pow(ratio, reference.l()) - 1.0) / (reference.l() * reference.s());
        return BigDecimal.valueOf(z).setScale(3, RoundingMode.HALF_UP);
    }

    /** WHO restricted LMS extension for weight-based indicators beyond ±3 SD. */
    public BigDecimal restrictedZScore(BigDecimal value, GrowthReference ref) {
        double z = zScore(value, ref).doubleValue();
        if (z > 3) {
            double three = rawValueAtZ(ref, 3), two = rawValueAtZ(ref, 2);
            z = 3 + (value.doubleValue() - three) / (three - two);
        } else if (z < -3) {
            double three = rawValueAtZ(ref, -3), two = rawValueAtZ(ref, -2);
            z = -3 + (value.doubleValue() - three) / (two - three);
        }
        return BigDecimal.valueOf(z).setScale(3, RoundingMode.HALF_UP);
    }

    private double rawValueAtZ(GrowthReference reference, double z) {
        return Math.abs(reference.l()) < 1e-12 ? reference.m()*Math.exp(reference.s()*z)
                : reference.m()*Math.pow(1+reference.l()*reference.s()*z,1/reference.l());
    }

    public BigDecimal valueAtZ(GrowthReference reference, double z) {
        double base = 1.0 + reference.l() * reference.s() * z;
        double value = Math.abs(reference.l()) < 1e-12
                ? reference.m() * Math.exp(reference.s() * z)
                : reference.m() * Math.pow(base, 1.0 / reference.l());
        return BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP);
    }
}
