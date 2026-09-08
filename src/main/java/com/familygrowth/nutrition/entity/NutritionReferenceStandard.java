package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("nutrition_reference_standard")
public class NutritionReferenceStandard extends BaseEntity {
    private String standardCode;
    private String standardName;
    private String version;
    private String sourceName;
    private String sourceUrl;
    private LocalDate effectiveDate;
}

