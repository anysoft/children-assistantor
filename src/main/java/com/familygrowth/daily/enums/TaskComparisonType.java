package com.familygrowth.daily.enums;

import java.math.BigDecimal;

public enum TaskComparisonType {
    MIN_TARGET, MAX_TARGET, BOOLEAN_TARGET;

    public boolean completed(BigDecimal actual, BigDecimal target) {
        if (actual == null) return false;
        return switch (this) {
            case MIN_TARGET -> actual.compareTo(target == null ? BigDecimal.ONE : target) >= 0;
            case MAX_TARGET -> target != null && actual.compareTo(target) <= 0;
            case BOOLEAN_TARGET -> actual.signum() > 0;
        };
    }
}
