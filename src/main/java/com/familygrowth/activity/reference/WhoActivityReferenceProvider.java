package com.familygrowth.activity.reference;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.familygrowth.activity.entity.*;
import com.familygrowth.activity.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@RequiredArgsConstructor
public class WhoActivityReferenceProvider implements ActivityReferenceProvider {
    private final ActivityReferenceStandardMapper standards;
    private final ActivityDurationReferenceMapper ranges;

    public String code() { return "WHO"; }

    public List<ActivityReferenceStandard> standards() {
        return standards.selectList(new LambdaQueryWrapper<ActivityReferenceStandard>()
                .eq(ActivityReferenceStandard::getStandardCode, code())
                .eq(ActivityReferenceStandard::getStatus, "ACTIVE")
                .orderByDesc(ActivityReferenceStandard::getStandardVersion));
    }

    public Reference reference(LocalDate birthday, LocalDate date) {
        if (birthday == null || date == null || date.isBefore(birthday))
            return new Reference(false, "缺少有效出生日期或记录日期", null, null);
        long months = ChronoUnit.MONTHS.between(birthday, date);
        var available = standards();
        if (available.isEmpty()) return new Reference(false, "权威参考数据尚未装载", null, null);
        // WHO 2020 covers 5–17; it must not hide WHO 2019's non-overlapping infant/preschool ranges.
        for (var standard : available) {
            var range = ranges.selectOne(new LambdaQueryWrapper<ActivityDurationReference>()
                    .eq(ActivityDurationReference::getStandardId, standard.getId())
                    .eq(ActivityDurationReference::getStatus, "ACTIVE")
                    .le(ActivityDurationReference::getMinAgeMonths, months)
                    .gt(ActivityDurationReference::getMaxAgeMonthsExclusive, months));
            if (range != null) return new Reference(true, null, standard, range);
        }
        return new Reference(false, "当前年龄不在已装载标准范围内", null, null);
    }
}
