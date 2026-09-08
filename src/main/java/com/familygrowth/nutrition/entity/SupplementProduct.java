package com.familygrowth.nutrition.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.nutrition.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("supplement_product")
public class SupplementProduct extends BaseEntity {
    private String brandName;
    private String productName;
    private SupplementType productType;
    private String barcode;
    private String servingDescription;
    private String versionLabel;
    private String dataSource;
}

