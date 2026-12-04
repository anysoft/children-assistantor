package com.familygrowth.health.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.health.enums.*;
import com.familygrowth.daily.enums.DailyLevel;
import com.familygrowth.daily.enums.StoolStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper=true)
@TableName("child_bowel_record")
public class BowelRecord extends BaseEntity {
    private Long childId;
    private Long healthEpisodeId;
    private LocalDate bowelDate;
    private String timezone;
    private String remark;
    private LocalDateTime occurredAt;
    private LocalDateTime occurredUtc;
    private BowelType stoolType;
    private Integer countValue;
    private Boolean bloodObserved;
    private Boolean mucusObserved;
    private Boolean painAssociated;
}
