package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_supplement_intake")
public class ChildSupplementIntake extends BaseEntity {
    private Long childId;
    private Long supplementProductId;
    private LocalDate intakeDate;
    private LocalTime intakeTime;
    private BigDecimal servingAmount;
    private String productName;
    private String versionLabel;
    private String dataSource;
    private String remark;
}

