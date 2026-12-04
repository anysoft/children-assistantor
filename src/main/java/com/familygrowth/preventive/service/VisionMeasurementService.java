package com.familygrowth.preventive.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.ChildTimeService;
import com.familygrowth.health.service.HealthTimeService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.preventive.dto.VisionMeasurementDtos.*;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.validation.annotation.Validated;
import java.time.LocalDate;
import java.util.List;

@Service @Validated @RequiredArgsConstructor
public class VisionMeasurementService {
    private final JdbcTemplate db;
    private final ChildPermissionService permissions;
    private final ChildDailyRecordMapper locks;
    private final ChildTimeService childTime;
    private final HealthTimeService time;
    private final AuditService audit;

    private void lock(long childId) {
        permissions.require(childId,ChildAction.MANAGE_VISION);
        if(locks.lockChild(childId)==null)throw new ResourceNotFoundException("儿童",childId);
        permissions.require(childId,ChildAction.MANAGE_VISION);
    }
    private void linked(long childId,Long examId) {
        if(examId!=null && db.queryForObject("SELECT COUNT(*) FROM child_vision_exam WHERE id=? AND child_id=? AND deleted=0",Integer.class,examId,childId)!=1)
            throw new ForbiddenException("不能关联其他儿童或已删除的视力检查");
    }
    private void range(LocalDate from,LocalDate to) {
        if(from==null||to==null||from.isAfter(to)||java.time.temporal.ChronoUnit.DAYS.between(from,to)>3660)
            throw new BusinessException("请提供不超过十年的日期范围");
    }

    public Axial getAxial(long id) {
        var row=requiredAxial(id);permissions.require(row.childId(),ChildAction.VIEW_VISION);return row;
    }
    public List<Axial> listAxial(long childId,LocalDate from,LocalDate to) {
        permissions.require(childId,ChildAction.VIEW_VISION);range(from,to);
        var rows=db.query("SELECT * FROM child_axial_length_record WHERE child_id=? AND deleted=0 AND measured_at BETWEEN ? AND ? ORDER BY measured_at,id LIMIT 1001",
                new DataClassRowMapper<>(Axial.class),childId,from,to);
        if(rows.size()>1000)throw new BusinessException("请缩小日期范围");return rows;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public Axial createAxial(long childId,@Valid AxialRequest r) {
        lock(childId);String zone=childTime.zone(childId).getId();validateAxial(childId,zone,r);
        long id=IdWorker.getId(),actor=SecurityUtils.currentUser().id();
        db.update("INSERT INTO child_axial_length_record(id,child_id,vision_exam_id,measured_at,timezone,right_eye_mm,left_eye_mm,device_name,institution_name,record_source,remark,created_by,updated_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)",
                id,childId,r.visionExamId(),r.measuredAt(),zone,r.rightEyeMm(),r.leftEyeMm(),r.deviceName(),r.institutionName(),r.recordSource().name(),r.remark(),actor,actor);
        audit.record("CREATE_AXIAL","CHILD_AXIAL_LENGTH_RECORD",id,childId,"recorded fact");return requiredAxial(id);
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public Axial updateAxial(long id,@Valid AxialRequest r) {
        var row=requiredAxial(id);lock(row.childId());row=requiredAxial(id);validateAxial(row.childId(),row.timezone(),r);
        db.update("UPDATE child_axial_length_record SET vision_exam_id=?,measured_at=?,right_eye_mm=?,left_eye_mm=?,device_name=?,institution_name=?,record_source=?,remark=?,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",
                r.visionExamId(),r.measuredAt(),r.rightEyeMm(),r.leftEyeMm(),r.deviceName(),r.institutionName(),r.recordSource().name(),r.remark(),SecurityUtils.currentUser().id(),id,row.childId());
        audit.record("UPDATE_AXIAL","CHILD_AXIAL_LENGTH_RECORD",id,row.childId(),"recorded fact");return requiredAxial(id);
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void deleteAxial(long id) {
        var row=requiredAxial(id);lock(row.childId());row=requiredAxial(id);
        db.update("UPDATE child_axial_length_record SET deleted=1,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",SecurityUtils.currentUser().id(),id,row.childId());
        audit.record("DELETE_AXIAL","CHILD_AXIAL_LENGTH_RECORD",id,row.childId(),"logical deletion");
    }
    private Axial requiredAxial(long id) {
        var rows=db.query("SELECT * FROM child_axial_length_record WHERE id=? AND deleted=0",new DataClassRowMapper<>(Axial.class),id);
        if(rows.isEmpty())throw new ResourceNotFoundException("Axial",id);return rows.getFirst();
    }
    private void validateAxial(long childId,String zone,AxialRequest r) {
        time.date(childId,r.measuredAt(),zone);linked(childId,r.visionExamId());
        if(r.rightEyeMm()==null&&r.leftEyeMm()==null)throw new BusinessException("至少记录一只眼的眼轴");
    }

    public Prescription getPrescription(long id) {
        var row=requiredPrescription(id);permissions.require(row.childId(),ChildAction.VIEW_VISION);return row;
    }
    public List<Prescription> listPrescription(long childId,LocalDate from,LocalDate to) {
        permissions.require(childId,ChildAction.VIEW_VISION);range(from,to);
        var rows=db.query("SELECT * FROM child_glasses_prescription WHERE child_id=? AND deleted=0 AND prescribed_at BETWEEN ? AND ? ORDER BY prescribed_at,id LIMIT 1001",
                new DataClassRowMapper<>(Prescription.class),childId,from,to);
        if(rows.size()>1000)throw new BusinessException("请缩小日期范围");return rows;
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public Prescription createPrescription(long childId,@Valid PrescriptionRequest r) {
        lock(childId);String zone=childTime.zone(childId).getId();validatePrescription(childId,zone,r);
        long id=IdWorker.getId(),actor=SecurityUtils.currentUser().id();
        db.update("INSERT INTO child_glasses_prescription(id,child_id,vision_exam_id,prescribed_at,timezone,right_sphere,right_cylinder,right_axis,left_sphere,left_cylinder,left_axis,pd_mm,valid_from,valid_to,institution_name,record_source,remark,created_by,updated_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                id,childId,r.visionExamId(),r.prescribedAt(),zone,r.rightSphere(),r.rightCylinder(),r.rightAxis(),r.leftSphere(),r.leftCylinder(),r.leftAxis(),r.pdMm(),r.validFrom(),r.validTo(),r.institutionName(),r.recordSource().name(),r.remark(),actor,actor);
        audit.record("CREATE_PRESCRIPTION","CHILD_GLASSES_PRESCRIPTION",id,childId,"recorded fact");return requiredPrescription(id);
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public Prescription updatePrescription(long id,@Valid PrescriptionRequest r) {
        var row=requiredPrescription(id);lock(row.childId());row=requiredPrescription(id);validatePrescription(row.childId(),row.timezone(),r);
        db.update("UPDATE child_glasses_prescription SET vision_exam_id=?,prescribed_at=?,right_sphere=?,right_cylinder=?,right_axis=?,left_sphere=?,left_cylinder=?,left_axis=?,pd_mm=?,valid_from=?,valid_to=?,institution_name=?,record_source=?,remark=?,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",
                r.visionExamId(),r.prescribedAt(),r.rightSphere(),r.rightCylinder(),r.rightAxis(),r.leftSphere(),r.leftCylinder(),r.leftAxis(),r.pdMm(),r.validFrom(),r.validTo(),r.institutionName(),r.recordSource().name(),r.remark(),SecurityUtils.currentUser().id(),id,row.childId());
        audit.record("UPDATE_PRESCRIPTION","CHILD_GLASSES_PRESCRIPTION",id,row.childId(),"recorded fact");return requiredPrescription(id);
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void deletePrescription(long id) {
        var row=requiredPrescription(id);lock(row.childId());row=requiredPrescription(id);
        db.update("UPDATE child_glasses_prescription SET deleted=1,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",SecurityUtils.currentUser().id(),id,row.childId());
        audit.record("DELETE_PRESCRIPTION","CHILD_GLASSES_PRESCRIPTION",id,row.childId(),"logical deletion");
    }
    private Prescription requiredPrescription(long id) {
        var rows=db.query("SELECT * FROM child_glasses_prescription WHERE id=? AND deleted=0",new DataClassRowMapper<>(Prescription.class),id);
        if(rows.isEmpty())throw new ResourceNotFoundException("Prescription",id);return rows.getFirst();
    }
    private void validatePrescription(long childId,String zone,PrescriptionRequest r) {
        time.date(childId,r.prescribedAt(),zone);linked(childId,r.visionExamId());
        if(r.rightSphere()==null&&r.rightCylinder()==null&&r.leftSphere()==null&&r.leftCylinder()==null)throw new BusinessException("至少记录一只眼的处方");
        if(r.validFrom()!=null&&r.validTo()!=null&&r.validTo().isBefore(r.validFrom()))throw new BusinessException("处方有效日期倒置");
    }
}

