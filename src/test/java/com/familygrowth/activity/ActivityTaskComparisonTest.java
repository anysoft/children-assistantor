package com.familygrowth.activity;

import com.familygrowth.daily.enums.TaskComparisonType;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.*;

class ActivityTaskComparisonTest {
    @Test void unknownNeverCompletesEvenWithZeroMaximum() {
        for(var type:TaskComparisonType.values())assertThat(type.completed(null,BigDecimal.ZERO)).isFalse();
    }
    @Test void screenUsesMaximumWhileOutdoorUsesMinimum() {
        assertThat(TaskComparisonType.MAX_TARGET.completed(BigDecimal.valueOf(35),BigDecimal.valueOf(60))).isTrue();
        assertThat(TaskComparisonType.MAX_TARGET.completed(BigDecimal.valueOf(61),BigDecimal.valueOf(60))).isFalse();
        assertThat(TaskComparisonType.MAX_TARGET.completed(BigDecimal.valueOf(60),BigDecimal.valueOf(60))).isTrue();
        assertThat(TaskComparisonType.MIN_TARGET.completed(BigDecimal.valueOf(35),BigDecimal.valueOf(60))).isFalse();
        assertThat(TaskComparisonType.MIN_TARGET.completed(BigDecimal.valueOf(60),BigDecimal.valueOf(60))).isTrue();
    }
    @Test void booleanIsIndependentOfNumericGoalAndMissingMaximumCannotPass() {
        assertThat(TaskComparisonType.BOOLEAN_TARGET.completed(BigDecimal.ONE,null)).isTrue();
        assertThat(TaskComparisonType.BOOLEAN_TARGET.completed(BigDecimal.ZERO,null)).isFalse();
        assertThat(TaskComparisonType.MAX_TARGET.completed(BigDecimal.ZERO,null)).isFalse();
    }
}
