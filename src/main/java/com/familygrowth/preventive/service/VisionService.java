package com.familygrowth.preventive.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.mapper.ChildDailyRecordMapper;
import com.familygrowth.daily.service.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.alert.enums.AlertLevel;
import com.familygrowth.health.service.HealthTimeService;
import com.familygrowth.medical.mapper.MedicalVisitMapper;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.preventive.dto.VisionDtos.*;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.validation.annotation.Validated;
import java.time.LocalDate;
import java.util.*;

@Service @Validated @RequiredArgsConstructor
public class VisionService {
    private final JdbcTemplate db;
    private final ChildPermissionService permissions;
    private final ChildDailyRecordMapper locks;
    private final ChildTimeService childTime;
    private final HealthTimeService time;
    private final MedicalVisitMapper medical;
    private final VisionCalculationService calculation;
    private final TimelineService timeline;
    private final AuditService audit;

    public Detail get(long id) {
        var exam=required(id);permissions.require(exam.childId(),ChildAction.VIEW_VISION);
        return detail(exam);
    }
    public List<Detail> list(long childId,LocalDate from,LocalDate to) {
        permissions.require(childId,ChildAction.VIEW_VISION);
        return query(childId,from,to);
    }
    /** Trend consumers retain scale/method/cycloplegic and eye; never merge incompatible series. */
    public List<Detail> trend(long childId,LocalDate from,LocalDate to) { return list(childId,from,to); }
    @PreAuthorize("hasAuthority('CHILD_READ')")
    public Detail adminDetail(long id) {
        var exam=required(id);audit.record("ADMIN_READ","CHILD_VISION_EXAM",id,exam.childId(),"vision detail");
        return detail(exam);
    }
    @PreAuthorize("hasAuthority('CHILD_READ')")
    public List<Detail> adminList(long childId,LocalDate from,LocalDate to) {
        var rows=query(childId,from,to);audit.record("ADMIN_READ","CHILD_VISION_EXAM",null,childId,"explicit child vision search");return rows;
    }
    private List<Detail> query(long childId,LocalDate from,LocalDate to) {
        if(from==null||to==null||from.isAfter(to)||java.time.temporal.ChronoUnit.DAYS.between(from,to)>3660)
            throw new BusinessException("请提供不超过十年的有效日期区间");
        var rows=db.query("SELECT * FROM child_vision_exam WHERE child_id=? AND deleted=0 AND exam_date BETWEEN ? AND ? ORDER BY exam_date,id LIMIT 1001",
                new DataClassRowMapper<>(Exam.class),childId,from,to);
        if(rows.size()>1000)throw new BusinessException("记录过多，请缩小查询日期范围");
        return rows.stream().map(this::detail).toList();
    }
    private Detail detail(Exam exam) {
        return new Detail(exam,db.query("SELECT * FROM child_refraction_record WHERE vision_exam_id=? AND child_id=? ORDER BY eye",
                new DataClassRowMapper<>(RefractionRow.class),exam.id(),exam.childId()));
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public Detail create(long childId,@Valid ExamRequest r) {
        lock(childId);String zone=childTime.zone(childId).getId();validate(childId,zone,r);
        long id=IdWorker.getId(),actor=SecurityUtils.currentUser().id();
        db.update("INSERT INTO child_vision_exam(id,child_id,exam_date,timezone,exam_type,acuity_scale,institution_name,doctor_name,uncorrected_visual_acuity_right,uncorrected_visual_acuity_left,corrected_visual_acuity_right,corrected_visual_acuity_left,medical_visit_id,record_source,next_followup_date,remark,created_by,updated_by) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                id,childId,r.examDate(),zone,r.examType().name(),r.acuityScale().name(),r.institutionName(),r.doctorName(),
                r.uncorrectedVisualAcuityRight(),r.uncorrectedVisualAcuityLeft(),r.correctedVisualAcuityRight(),r.correctedVisualAcuityLeft(),
                r.medicalVisitId(),r.recordSource().name(),r.nextFollowupDate(),r.remark(),actor,actor);
        refractions(id,childId,r.refractions());publish(required(id));
        audit.record("CREATE_VISION_EXAM","CHILD_VISION_EXAM",id,childId,"date="+r.examDate());return detail(required(id));
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public Detail update(long id,@Valid ExamRequest r) {
        var exam=required(id);lock(exam.childId());exam=required(id);validate(exam.childId(),exam.timezone(),r);
        db.update("UPDATE child_vision_exam SET exam_date=?,exam_type=?,acuity_scale=?,institution_name=?,doctor_name=?,uncorrected_visual_acuity_right=?,uncorrected_visual_acuity_left=?,corrected_visual_acuity_right=?,corrected_visual_acuity_left=?,medical_visit_id=?,record_source=?,next_followup_date=?,remark=?,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",
                r.examDate(),r.examType().name(),r.acuityScale().name(),r.institutionName(),r.doctorName(),r.uncorrectedVisualAcuityRight(),
                r.uncorrectedVisualAcuityLeft(),r.correctedVisualAcuityRight(),r.correctedVisualAcuityLeft(),r.medicalVisitId(),
                r.recordSource().name(),r.nextFollowupDate(),r.remark(),SecurityUtils.currentUser().id(),id,exam.childId());
        // These are components of a replaced exam, not independent longitudinal events.
        db.update("DELETE FROM child_refraction_record WHERE vision_exam_id=? AND child_id=?",id,exam.childId());
        refractions(id,exam.childId(),r.refractions());publish(required(id));
        audit.record("UPDATE_VISION_EXAM","CHILD_VISION_EXAM",id,exam.childId(),"date="+r.examDate());return detail(required(id));
    }
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public void delete(long id) {
        var exam=required(id);lock(exam.childId());exam=required(id);
        db.update("UPDATE child_vision_exam SET deleted=1,updated_by=?,updated_at=UTC_TIMESTAMP(3) WHERE id=? AND child_id=? AND deleted=0",
                SecurityUtils.currentUser().id(),id,exam.childId());
        timeline.removeSource(exam.childId(),"VISION_EXAM",id);
        audit.record("DELETE_VISION_EXAM","CHILD_VISION_EXAM",id,exam.childId(),"logical deletion; refraction retained");
    }
    private void validate(long childId,String zone,ExamRequest r) {
        time.date(childId,r.examDate(),zone);
        if(r.nextFollowupDate()!=null&&r.nextFollowupDate().isBefore(r.examDate()))throw new BusinessException("复查日期不能早于检查日期");
        if(r.medicalVisitId()!=null) {
            var visit=medical.selectById(r.medicalVisitId());
            if(visit==null||visit.getChildId()!=childId)throw new ForbiddenException("不能关联其他儿童或已删除的就医记录");
        }
        Set<Eye> eyes=new HashSet<>();
        for(var value:r.refractions())if(!eyes.add(value.eye()))throw new BusinessException("同一检查每只眼只能有一条验光记录");
    }
    private void refractions(long id,long childId,List<Refraction> values) {
        for(var r:values)db.update("INSERT INTO child_refraction_record(id,vision_exam_id,child_id,eye,sphere_diopter,cylinder_diopter,axis_degree,spherical_equivalent,measurement_method,cycloplegic,remark) VALUES(?,?,?,?,?,?,?,?,?,?,?)",
                IdWorker.getId(),id,childId,r.eye().name(),r.sphereDiopter(),r.cylinderDiopter(),r.axisDegree(),
                calculation.sphericalEquivalent(r.sphereDiopter(),r.cylinderDiopter()),r.measurementMethod(),r.cycloplegic().name(),r.remark());
    }
    private void lock(long childId) {
        permissions.require(childId,ChildAction.MANAGE_VISION);
        if(locks.lockChild(childId)==null)throw new ResourceNotFoundException("儿童",childId);
        permissions.require(childId,ChildAction.MANAGE_VISION);
    }
    private Exam required(long id) {
        var rows=db.query("SELECT * FROM child_vision_exam WHERE id=? AND deleted=0",new DataClassRowMapper<>(Exam.class),id);
        if(rows.isEmpty())throw new ResourceNotFoundException("视力检查",id);return rows.getFirst();
    }
    private void publish(Exam e) {
        timeline.publishAt(e.childId(),TimelineEventType.MEDICAL,"视力检查",e.institutionName()==null?"已记录视力检查":e.institutionName(),
                "VISION_EXAM",e.id(),AlertLevel.INFO,TimelineVisibility.GUARDIAN_ONLY,"vision-exam:"+e.id(),SecurityUtils.currentUserIdOrNull(),e.examDate().atStartOfDay());
    }
}
