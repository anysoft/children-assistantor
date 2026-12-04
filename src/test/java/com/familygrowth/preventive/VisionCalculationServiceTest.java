package com.familygrowth.preventive;

import com.familygrowth.preventive.service.VisionCalculationService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class VisionCalculationServiceTest {
    private final VisionCalculationService service = new VisionCalculationService();
    @Test void preservesSignedDecimalArithmetic() {
        assertThat(service.sphericalEquivalent(new BigDecimal("-2.00"), new BigDecimal("-1.00"))).isEqualByComparingTo("-2.50");
        assertThat(service.sphericalEquivalent(new BigDecimal("1.25"), new BigDecimal("0.25"))).isEqualByComparingTo("1.375");
    }
    @Test void missingInputsAreNotTreatedAsZeroOrDiagnosis() {
        assertThat(service.sphericalEquivalent(null, BigDecimal.ZERO)).isNull();
        assertThat(service.sphericalEquivalent(BigDecimal.ZERO, null)).isNull();
        assertThat(service.sphericalEquivalent(BigDecimal.ZERO, BigDecimal.ZERO)).isEqualByComparingTo("0");
    }
}
