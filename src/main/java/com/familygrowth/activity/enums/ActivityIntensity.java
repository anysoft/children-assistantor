package com.familygrowth.activity.enums;

public enum ActivityIntensity {
    VERY_LIGHT, LIGHT, MODERATE, VIGOROUS, VERY_VIGOROUS, UNKNOWN;

    public boolean isMvpa() {
        return this == MODERATE || isVigorous();
    }

    public boolean isVigorous() {
        return this == VIGOROUS || this == VERY_VIGOROUS;
    }
}
