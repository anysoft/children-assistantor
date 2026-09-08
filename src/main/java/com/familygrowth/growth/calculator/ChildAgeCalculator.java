package com.familygrowth.growth.calculator;

import com.familygrowth.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;

@Component
public class ChildAgeCalculator {
    public ChildAge calculate(LocalDate birthday, LocalDate measurementDate) {
        if (birthday == null) throw new BusinessException("儿童生日不能为空");
        if (measurementDate == null) throw new BusinessException("测量日期不能为空");
        if (measurementDate.isBefore(birthday)) throw new BusinessException("测量日期不能早于儿童生日");
        Period period = Period.between(birthday, measurementDate);
        return new ChildAge(
                period.getYears(),
                period.getMonths(),
                period.getDays(),
                ChronoUnit.MONTHS.between(birthday, measurementDate),
                ChronoUnit.DAYS.between(birthday, measurementDate)
        );
    }
}
