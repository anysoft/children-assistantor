package com.familygrowth.growth.calculator;

public record ChildAge(
        int years,
        int months,
        int days,
        long totalMonths,
        long totalDays
) {
    public String display() {
        return years + "岁" + months + "个月" + days + "天";
    }
}
