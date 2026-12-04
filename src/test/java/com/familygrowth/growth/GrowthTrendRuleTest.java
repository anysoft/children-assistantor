package com.familygrowth.growth;
import com.familygrowth.growth.entity.*;
import com.familygrowth.growth.service.*;
import com.familygrowth.growth.rule.GrowthRuleEngine;
import com.familygrowth.alert.enums.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class GrowthTrendRuleTest {
    final GrowthProperties props=new GrowthProperties();
    final GrowthTrendService trends=new GrowthTrendService(props);
    GrowthRecord record(long id,String date,String height,String weight) {
        var r=new GrowthRecord();r.setId(id);r.setMeasurementDate(LocalDate.parse(date));r.setHeightCm(new BigDecimal(height));r.setWeightKg(new BigDecimal(weight));r.setBmi(new BigDecimal("15"));return r;
    }
    GrowthRuleEngine.Point point(GrowthRecord r,String z) {
        var a=new GrowthAnalysis();a.setAgeMonths(84L);a.setBmiZScore(new BigDecimal(z));return new GrowthRuleEngine.Point(r,a);
    }
    GrowthRuleEngine.Point percentilePoint(long id,String date,String height,String percentile) {
        var a=new GrowthAnalysis();a.setAgeMonths(84L);a.setBmiZScore(BigDecimal.ZERO);a.setHeightPercentile(new BigDecimal(percentile));
        return new GrowthRuleEngine.Point(record(id,date,height,"20"),a);
    }
    @Test void latestSameDayWinsButNearbyPointsHaveNoAnnualVelocity() {
        var a=record(1,"2026-09-01","120","20");var b=record(2,"2026-09-01","121","21");var c=record(3,"2026-09-07","122","21");
        assertThat(trends.dailyLatest(List.of(b,c,a))).containsExactly(b,c);
        assertThat(trends.calculate(List.of(a,b,c)).heightVelocityCmPerYear()).isNull();
    }
    @Test void periodsUseActualMeasurementIntervalsAndEmptyIsNull() {
        assertThat(trends.calculate(List.of()).latest()).isNull();
        var t=trends.calculate(List.of(record(1,"2026-06-01","120","20"),record(2,"2026-09-01","122","21")));
        assertThat(t.period3m().heightDeltaCm()).isEqualByComparingTo("2");
        assertThat(t.period3m().intervalDays()).isEqualTo(92);
        assertThat(t.period6m()).isNull();
        assertThat(t.heightVelocityCmPerYear()).isCloseTo(2*365.25/92,within(.0001));
    }
    @Test void singleAbnormalIsNoticeAndPersistentSpacedRecordIsWarning() {
        var engine=new GrowthRuleEngine(props);
        var first=point(record(1,"2026-07-01","120","20"),"-2.5");
        var second=point(record(2,"2026-09-01","121","21"),"-2.4");
        assertThat(engine.evaluate(List.of(first))).singleElement().satisfies(c->assertThat(c.level()).isEqualTo(AlertLevel.NOTICE));
        assertThat(engine.evaluate(List.of(first,second))).anySatisfy(c->{assertThat(c.type()).isEqualTo(AlertType.GROWTH_BMI_LOW);assertThat(c.level()).isEqualTo(AlertLevel.WARNING);});
        props.getAlert().setEnabled(false);
        assertThat(engine.evaluate(List.of(first,second))).isEmpty();
    }
    @Test void sixAndTwelveMonthChangesUseRealDatesAndNeedNearbyBaselines() {
        var latest=record(4,"2026-09-01","126","23");
        var t=trends.calculate(List.of(
                record(1,"2025-09-01","119","19"),
                record(2,"2026-03-01","122","21"),
                record(3,"2026-06-01","124","22"), latest));
        assertThat(t.period3m().heightDeltaCm()).isEqualByComparingTo("2");
        assertThat(t.period6m().heightDeltaCm()).isEqualByComparingTo("4");
        assertThat(t.period12m().heightDeltaCm()).isEqualByComparingTo("7");
        assertThat(trends.calculate(List.of(record(5,"2026-01-01","120","20"),latest)).period6m()).isNull();
    }
    @Test void percentileDropRequiresThreeMonotonicPointsNinetyDaysAndConfiguredMagnitude() {
        var engine=new GrowthRuleEngine(props);
        var first=percentilePoint(1,"2026-01-01","120","70");
        var second=percentilePoint(2,"2026-04-01","122","58");
        var third=percentilePoint(3,"2026-07-01","124","45");
        assertThat(engine.evaluate(List.of(first,second))).noneMatch(c->c.type()==AlertType.GROWTH_PERCENTILE_DROP);
        assertThat(engine.evaluate(List.of(first,second,third))).anySatisfy(c->{
            assertThat(c.type()).isEqualTo(AlertType.GROWTH_PERCENTILE_DROP);
            assertThat(c.level()).isEqualTo(AlertLevel.WARNING);
        });
        third.analysis().setHeightPercentile(new BigDecimal("60"));
        assertThat(engine.evaluate(List.of(first,second,third))).noneMatch(c->c.type()==AlertType.GROWTH_PERCENTILE_DROP);
    }
}
