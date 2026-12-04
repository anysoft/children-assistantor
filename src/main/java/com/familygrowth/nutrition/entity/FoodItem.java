package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("food_item")
public class FoodItem extends BaseEntity {
    private Long ownerChildId;
    private String foodCode;
    private String nameCn;
    private String nameEn;
    private FoodCategory foodCategory;
    private FoodType foodType;
    private String brandName;
    private String barcode;
    private String description;
    private NutritionBasisType defaultBasisType;
    private BigDecimal defaultBasisAmount;
    private BigDecimal ediblePortionPercent;
    private String dataSource;
    private String dataSourceVersion;
    private String versionLabel;
    private Boolean verified;
}

