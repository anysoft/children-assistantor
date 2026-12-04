package com.familygrowth.activity.service;

import com.familygrowth.activity.enums.ActivityIntensity;
import org.springframework.stereotype.Service;

/** Database type defaults aid input; explicit UNKNOWN must never silently become MVPA. */
@Service
public class ActivityIntensityEvaluator {
    public record Classification(ActivityIntensity intensity, boolean mvpa, boolean vigorous) {}

    public Classification evaluate(ActivityIntensity reported, ActivityIntensity typeDefault) {
        ActivityIntensity intensity = reported != null ? reported
                : typeDefault != null ? typeDefault : ActivityIntensity.UNKNOWN;
        return new Classification(intensity, intensity.isMvpa(), intensity.isVigorous());
    }
}
