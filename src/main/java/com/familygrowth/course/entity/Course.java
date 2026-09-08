package com.familygrowth.course.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.course.enums.CourseType;
import lombok.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("course")
public class Course extends BaseEntity {
    private Long childId; private String courseName; private CourseType courseType;
    private String teacherName; private String location; private String remark;
}
