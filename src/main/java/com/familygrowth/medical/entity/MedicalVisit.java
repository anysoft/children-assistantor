package com.familygrowth.medical.entity;
import com.baomidou.mybatisplus.annotation.*;
import com.familygrowth.common.entity.BaseEntity;
import com.familygrowth.medical.enums.*;
import lombok.*;
import java.time.*;
@Data @EqualsAndHashCode(callSuper=true) @TableName("child_medical_visit")
public class MedicalVisit extends BaseEntity {
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Long childId;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private Long healthEpisodeId;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDate visitDate;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime visitStartedAt;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime visitEndedAt;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime startUtc;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private LocalDateTime endUtc;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String timezone;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String hospitalName;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String hospitalCode;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String departmentName;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String departmentCode;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String doctorName;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String visitReason;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String chiefComplaint;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String visitSummary;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private String medicalRecordNumber;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private VisitType visitType;
    @TableField(updateStrategy=FieldStrategy.ALWAYS)
    private VisitStatus visitStatus;
}

