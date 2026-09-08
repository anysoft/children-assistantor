package com.familygrowth.children.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.familygrowth.children.enums.Gender;
import com.familygrowth.common.entity.BaseEntity;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("child")
public class Child extends BaseEntity {
    private Long familyId;
    private String name;
    private String nickname;
    private Gender gender;
    private LocalDate birthday;
    private String avatarUrl;
    private String timezone;
    private String schoolName;
    private String gradeName;
    private String className;
    private BigDecimal birthHeightCm;
    private BigDecimal birthWeightKg;
    private String remark;
}
