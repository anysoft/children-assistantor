package com.familygrowth.daily.vo;
import com.familygrowth.daily.enums.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Map;
public record DailySummaryView(LocalDate date,Map<String,MealStatus> meals,Integer milkMl,Integer waterMl,boolean fruitCompleted,boolean vegetableCompleted,Integer sleepMinutes,Integer exerciseMinutes,Integer outdoorMinutes,Integer screenMinutes,DailyLevel appetite,DailyLevel energy,long pendingTasks,long alerts,
 BigDecimal eggCount,MealStatus fruitStatus,MealStatus vegetableStatus,DailyLevel mood,long completedTaskCount,long totalTaskCount,long pendingTaskCount,long activeAlertCount,int recordedFieldCount,int totalFieldCount) {}
