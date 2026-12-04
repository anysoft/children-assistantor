package com.familygrowth.growth;

import com.familygrowth.children.enums.Gender;
import com.familygrowth.common.exception.BusinessException;
import com.familygrowth.growth.calculator.*;
import com.familygrowth.growth.enums.*;
import com.familygrowth.growth.standard.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.assertj.core.api.Assertions.*;

class GrowthCalculationTest {
    final ChildAgeCalculator ages = new ChildAgeCalculator();
    final GrowthZScoreCalculator z = new GrowthZScoreCalculator();
    final WhoGrowthStandardProvider who = new WhoGrowthStandardProvider(z, new GrowthPercentileCalculator());

    @Test void bmiUsesMetresAndRoundsOnce() {
        var calculator = new GrowthCalculator();
        assertThat(calculator.bmi(new BigDecimal("123.5"), new BigDecimal("21.2"))).isEqualByComparingTo("13.90");
        assertThatThrownBy(() -> calculator.bmi(BigDecimal.ZERO, BigDecimal.ONE)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> calculator.bmi(BigDecimal.ONE, BigDecimal.ZERO)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> calculator.bmi(null, BigDecimal.ONE)).isInstanceOf(BusinessException.class);
    }
    @Test void ageIsAtMeasurementAndSupportsLeapBirthday() {
        var birthday = LocalDate.of(2020, 5, 10);
        assertThat(ages.calculate(birthday, birthday)).isEqualTo(new ChildAge(0, 0, 0, 0, 0));
        assertThat(ages.calculate(birthday, LocalDate.of(2021, 1, 9)).display()).isEqualTo("0岁7个月30天");
        assertThat(ages.calculate(birthday, LocalDate.of(2021, 5, 10)).totalMonths()).isEqualTo(12);
        var age = ages.calculate(LocalDate.of(2020,2,29), LocalDate.of(2024,2,29));
        assertThat(age.years()).isEqualTo(4);
        assertThat(age.totalMonths()).isEqualTo(48);
        assertThat(age.totalDays()).isEqualTo(1461);
        assertThatThrownBy(() -> ages.calculate(LocalDate.of(2020,1,1), LocalDate.of(2019,1,1))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> ages.calculate(null, LocalDate.now())).isInstanceOf(BusinessException.class);
    }
    @Test void lmsMedianAndLZeroCase() {
        assertThat(z.zScore(new BigDecimal("20"), new GrowthReference(0,20,.1,"TEST"))).isEqualByComparingTo("0");
        assertThat(z.zScore(new BigDecimal("24"), new GrowthReference(1,20,.1,"TEST"))).isEqualByComparingTo("2");
    }
    @Test void officialWhoRestrictedLmsWorkedExamples() {
        // WHO computation.pdf, pages 4–5 (not a synthetic reference dataset).
        assertThat(z.restrictedZScore(new BigDecimal("30"),new GrowthReference(-1.7862,16.9392,.11070,"WHO-2007")).doubleValue()).isCloseTo(3.35,within(.01));
        assertThat(z.restrictedZScore(new BigDecimal("14"),new GrowthReference(-1.3529,20.4951,.12579,"WHO-2007")).doubleValue()).isCloseTo(-3.80,within(.01));
    }
    @Test void officialNewbornAndSchoolAgeMedians() {
        var newborn=who.assess(Gender.FEMALE,ages.calculate(LocalDate.of(2026,1,1),LocalDate.of(2026,1,1)),GrowthMetric.HEIGHT_FOR_AGE,new BigDecimal("49.1477"));
        assertThat(newborn.zScore()).isEqualByComparingTo("0");
        assertThat(newborn.percentile().doubleValue()).isCloseTo(50,within(.01));
        var school=who.assess(Gender.FEMALE,ages.calculate(LocalDate.of(2020,1,1),LocalDate.of(2025,2,1)),GrowthMetric.HEIGHT_FOR_AGE,new BigDecimal("109.6016"));
        assertThat(school.zScore()).isEqualByComparingTo("0");
        assertThat(school.standardVersion()).isEqualTo("WHO-2007");
    }
    @Test void unsupportedGenderAndOlderWeightNeverInventReference() {
        var age=ages.calculate(LocalDate.of(2010,1,1),LocalDate.of(2026,1,1));
        assertThatThrownBy(() -> who.assess(Gender.UNKNOWN,age,GrowthMetric.HEIGHT_FOR_AGE,new BigDecimal("160"))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> who.assess(Gender.MALE,age,GrowthMetric.WEIGHT_FOR_AGE,new BigDecimal("50"))).isInstanceOf(BusinessException.class);
        assertThat(new ChinaGrowthStandardProvider().metadata().available()).isFalse();
    }
    @Test void curveHasOrderedRealPercentilesAndStopsWeightAt120Months() {
        var curve=who.curve(Gender.MALE,GrowthMetric.HEIGHT_FOR_AGE,0,228);
        assertThat(curve).hasSize(229);
        for(var p:curve) assertThat(new BigDecimal[]{p.p3(),p.p10(),p.p25(),p.p50(),p.p75(),p.p90(),p.p97()}).isSorted();
        assertThat(who.curve(Gender.FEMALE,GrowthMetric.WEIGHT_FOR_AGE,119,130)).hasSize(2);
    }
    @Test void metadataExposesAuditableDatasetIdentity() {
        var metadata = who.metadata();
        assertThat(metadata.versions()).containsExactly("WHO-2006", "WHO-2007");
        assertThat(metadata.artifactSha256()).isEqualTo("4a3222eeb533c017790e729d63ddbe8f331ac36ba7b5071b5351590faddadb13");
        assertThat(metadata.sourceManifest()).isEqualTo("growth/who/manifest.properties");
        assertThat(new ChinaGrowthStandardProvider().metadata()).satisfies(china -> {
            assertThat(china.available()).isFalse();
            assertThat(china.versions()).isEmpty();
            assertThat(china.artifactSha256()).isNull();
        });
    }
}
