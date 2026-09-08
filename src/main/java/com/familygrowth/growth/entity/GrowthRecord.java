package com.familygrowth.growth.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.growth.enums.MeasurementSource;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_growth_record")
public class GrowthRecord extends BaseEntity {
 private Long childId;
 private LocalDate measurementDate;
 private BigDecimal heightCm, weightKg, bmi;
 @com.baomidou.mybatisplus.annotation.TableField(updateStrategy=com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS)
 private BigDecimal headCircumferenceCm;
 @com.baomidou.mybatisplus.annotation.TableField(updateStrategy=com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS)
 private BigDecimal waistCircumferenceCm;
 @com.baomidou.mybatisplus.annotation.TableField(updateStrategy=com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS)
 private BigDecimal bodyFatPercent;
 private MeasurementSource measurementSource;
 @com.baomidou.mybatisplus.annotation.TableField(updateStrategy=com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS)
 private String measurementNote;
}
