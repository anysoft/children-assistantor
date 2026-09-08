package com.familygrowth.growth.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.growth.enums.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_growth_analysis")
public class GrowthAnalysis extends BaseEntity {
 private Long growthRecordId, childId, ageMonths;
 private GrowthStandardCode standardCode;
 private String standardVersion, source, note;
 @com.baomidou.mybatisplus.annotation.TableField(updateStrategy=com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS) private BigDecimal heightZScore;
 @com.baomidou.mybatisplus.annotation.TableField(updateStrategy=com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS) private BigDecimal heightPercentile;
 @com.baomidou.mybatisplus.annotation.TableField(updateStrategy=com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS) private BigDecimal weightZScore;
 @com.baomidou.mybatisplus.annotation.TableField(updateStrategy=com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS) private BigDecimal weightPercentile;
 @com.baomidou.mybatisplus.annotation.TableField(updateStrategy=com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS) private BigDecimal bmiZScore;
 @com.baomidou.mybatisplus.annotation.TableField(updateStrategy=com.baomidou.mybatisplus.annotation.FieldStrategy.ALWAYS) private BigDecimal bmiPercentile;
 private GrowthAnalysisStatus analysisStatus;
 private LocalDateTime calculatedAt;
}
