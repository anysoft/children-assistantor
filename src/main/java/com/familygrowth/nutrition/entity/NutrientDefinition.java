package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("nutrient_definition")
public class NutrientDefinition extends BaseEntity {
    private String nutrientCode;
    private String nutrientNameCn;
    private String nutrientNameEn;
    private String category;
    private String defaultUnit;
    private Integer displayPrecision;
    private Integer sortOrder;
    private Boolean isCore;
}

