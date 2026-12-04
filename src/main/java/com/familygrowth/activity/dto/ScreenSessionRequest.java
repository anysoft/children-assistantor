package com.familygrowth.activity.dto;

import com.familygrowth.activity.enums.*;
import jakarta.validation.constraints.*;
import java.time.*;

public record ScreenSessionRequest(@NotNull ScreenDeviceType deviceType, @NotNull ScreenUsageType usageType,
        LocalDate screenDate, LocalDateTime startedAt, LocalDateTime endedAt, Integer durationMinutes,
        Boolean isEducational, Boolean isBackgroundScreen, @Size(max=2000) String remark,Boolean reportedZero) {
    public ScreenSessionRequest(ScreenDeviceType deviceType,ScreenUsageType usageType,LocalDate screenDate,LocalDateTime startedAt,
            LocalDateTime endedAt,Integer durationMinutes,Boolean isEducational,Boolean isBackgroundScreen,String remark){
        this(deviceType,usageType,screenDate,startedAt,endedAt,durationMinutes,isEducational,isBackgroundScreen,remark,false);
    }
}
