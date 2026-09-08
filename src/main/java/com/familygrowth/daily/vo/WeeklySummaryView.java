package com.familygrowth.daily.vo;
import java.time.LocalDate;
public record WeeklySummaryView(LocalDate from,LocalDate to,int recordedDays,Double averageMilkMl,Double averageWaterMl,Double averageSleepMinutes,Double averageExerciseMinutes,Double averageOutdoorMinutes,Double averageScreenMinutes,Double breakfastCompletionRate,long fruitDays,long vegetableDays,long abnormalStoolCount,long symptomDays,
 long milkSampleDays,long waterSampleDays,long sleepSampleDays,long exerciseSampleDays,long outdoorSampleDays,long screenSampleDays,long breakfastRecordedDays,long feverDays,Double taskCompletionRate) {}
