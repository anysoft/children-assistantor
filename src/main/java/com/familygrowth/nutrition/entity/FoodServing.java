package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("food_serving")
public class FoodServing extends BaseEntity {
    private Long foodId;
    private String servingName;
    private String servingUnit;
    private BigDecimal gramsEquivalent;
    private BigDecimal mlEquivalent;
    private Boolean isDefault;
    private DataQuality dataQuality;
    private Integer sortOrder;
}

