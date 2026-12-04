package com.familygrowth.growth.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.familygrowth.alert.entity.AlertEvent;
import com.familygrowth.alert.enums.*;
import com.familygrowth.alert.mapper.AlertEventMapper;
import com.familygrowth.alert.service.AlertService;
import com.familygrowth.children.entity.Child;
import com.familygrowth.children.mapper.ChildMapper;
import com.familygrowth.common.api.PageResponse;
import com.familygrowth.common.exception.*;
import com.familygrowth.daily.service.*;
import com.familygrowth.daily.enums.*;
import com.familygrowth.growth.calculator.*;
import com.familygrowth.growth.dto.*;
import com.familygrowth.growth.entity.*;
import com.familygrowth.growth.enums.*;
import com.familygrowth.growth.mapper.*;
import com.familygrowth.growth.rule.GrowthRuleEngine;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
@Service @RequiredArgsConstructor
public class GrowthRecordService {
 private final GrowthRecordMapper mapper;private final ChildMapper children;private final ChildPermissionService permissions;
 private final ChildTimeService time;private final ChildAgeCalculator ages;private final GrowthCalculator calculator;
 private final GrowthAnalysisService analyses;private final GrowthTrendService trends;private final GrowthProperties properties;
 private final TimelineService timeline;private final GrowthRuleEngine rules;private final AlertService alerts;private final AuditService audit;
 private final AlertEventMapper alertEvents;
 public GrowthRecord get(long id){var r=required(id);permissions.require(r.getChildId(),ChildAction.VIEW_GROWTH);return r;}
 private GrowthRecord required(long id){var r=mapper.selectById(id);if(r==null)throw new ResourceNotFoundException("生长记录",id);return r;}
 private Child child(long id){var c=children.selectById(id);if(c==null)throw new ResourceNotFoundException("儿童",id);return c;}
 @Transactional public GrowthRecord create(long childId,GrowthRecordRequest request){
  permissions.require(childId,ChildAction.CREATE_GROWTH);mapper.lockChild(childId);var c=child(childId);validate(c,request);var r=new GrowthRecord();r.setChildId(childId);copy(request,r);mapper.insert(r);saved(c,r,"CREATE_GROWTH_RECORD");return r;
 }
 @Transactional public GrowthRecord update(long id,GrowthRecordRequest request){
  var r=required(id);permissions.require(r.getChildId(),ChildAction.MANAGE_GROWTH);mapper.lockChild(r.getChildId());var c=child(r.getChildId());validate(c,request);copy(request,r);mapper.updateById(r);saved(c,r,"UPDATE_GROWTH_RECORD");return r;
 }
 @Transactional public void delete(long id){
  var r=required(id);permissions.require(r.getChildId(),ChildAction.MANAGE_GROWTH);mapper.lockChild(r.getChildId());mapper.deleteById(id);timeline.removeSource(r.getChildId(),"GROWTH_RECORD",id);audit.record("DELETE_GROWTH_RECORD","GROWTH_RECORD",id,r.getChildId(),null);
 }
 public PageResponse<GrowthRecord> list(long childId,LocalDate from,LocalDate to,long page,long size){permissions.require(childId,ChildAction.VIEW_GROWTH);return page(childId,from,to,page,size);}
 public PageResponse<GrowthRecord> adminList(long childId,LocalDate from,LocalDate to,long page,long size){audit.record("ADMIN_READ","GROWTH_RECORD",null,childId,"from="+from+",to="+to);return page(childId,from,to,page,size);}
 private PageResponse<GrowthRecord> page(long childId,LocalDate from,LocalDate to,long page,long size){
  if(page<1||size<1||size>100||from!=null&&to!=null&&from.isAfter(to))throw new BusinessException("查询参数无效");
  return PageResponse.of(mapper.selectPage(Page.of(page,size),query(childId,from,to)));
 }
 private LambdaQueryWrapper<GrowthRecord> query(long childId,LocalDate from,LocalDate to){return new LambdaQueryWrapper<GrowthRecord>().eq(GrowthRecord::getChildId,childId).ge(from!=null,GrowthRecord::getMeasurementDate,from).le(to!=null,GrowthRecord::getMeasurementDate,to).orderByDesc(GrowthRecord::getMeasurementDate).orderByDesc(GrowthRecord::getCreatedAt).orderByDesc(GrowthRecord::getId);}
 @Transactional public GrowthAnalysis analysis(long id,GrowthStandardCode code){var r=get(id);return analyses.recalculate(child(r.getChildId()),r,code==null?properties.getDefaultStandard():code);}
 @Transactional public GrowthAnalysis adminAnalysis(long id,GrowthStandardCode code){var r=required(id);audit.record("ADMIN_READ","GROWTH_ANALYSIS",id,r.getChildId(),null);return analyses.recalculate(child(r.getChildId()),r,code==null?properties.getDefaultStandard():code);}
 public record Point(GrowthRecord record,ChildAge age,GrowthAnalysis analysis) {}
 public record Summary(GrowthRecord latest,ChildAge age,GrowthAnalysis analysis,GrowthTrendService.Trend trend,GrowthStandardCode standardCode,long activeAlertCount,AlertEvent latestAlert) {}
 @Transactional public List<Point> trend(long childId,LocalDate from,LocalDate to,GrowthStandardCode code){
  permissions.require(childId,ChildAction.VIEW_GROWTH);var c=child(childId);var standard=code==null?properties.getDefaultStandard():code;
  return trends.dailyLatest(mapper.selectList(query(childId,from,to))).stream().map(r->new Point(r,ages.calculate(c.getBirthday(),r.getMeasurementDate()),analyses.recalculate(c,r,standard))).toList();
 }
 @Transactional public Summary summary(long childId,GrowthStandardCode code){
  permissions.require(childId,ChildAction.VIEW_GROWTH);var c=child(childId);var standard=code==null?properties.getDefaultStandard():code;
  var trend=trends.calculate(mapper.selectList(query(childId,null,null)));var r=trend.latest();
  long activeAlertCount=alertEvents.selectCount(new LambdaQueryWrapper<AlertEvent>().eq(AlertEvent::getChildId,childId).eq(AlertEvent::getSourceType,SourceType.GROWTH_RECORD).eq(AlertEvent::getEventStatus,AlertEventStatus.TRIGGERED));
  AlertEvent latestAlert=alertEvents.selectOne(new LambdaQueryWrapper<AlertEvent>().eq(AlertEvent::getChildId,childId).eq(AlertEvent::getSourceType,SourceType.GROWTH_RECORD).orderByDesc(AlertEvent::getScheduledAt).orderByDesc(AlertEvent::getId).last("LIMIT 1"));
  return new Summary(r,r==null?null:ages.calculate(c.getBirthday(),r.getMeasurementDate()),r==null?null:analyses.recalculate(c,r,standard),trend,standard,activeAlertCount,latestAlert);
 }
 private void saved(Child c,GrowthRecord r,String action){
  audit.record(action,"GROWTH_RECORD",r.getId(),c.getId(),"measurementDate="+r.getMeasurementDate());
  timeline.publishAt(c.getId(),TimelineEventType.GROWTH,"记录身高体重","身高 "+r.getHeightCm()+"cm · 体重 "+r.getWeightKg()+"kg · BMI "+r.getBmi(),"GROWTH_RECORD",r.getId(),AlertLevel.INFO,TimelineVisibility.GUARDIAN_ONLY,"growth:"+r.getId(),SecurityUtils.currentUserIdOrNull(),r.getMeasurementDate().atTime(time.now(c.getId()).toLocalTime()));
  var history=trends.dailyLatest(mapper.selectList(query(c.getId(),null,null)));
  var points=history.stream().map(row->new GrowthRuleEngine.Point(row,analyses.recalculate(c,row,properties.getDefaultStandard()))).toList();
  for(var candidate:rules.evaluate(points)){
   var e=new AlertEvent();e.setChildId(c.getId());e.setAlertType(candidate.type());e.setSourceType(SourceType.GROWTH_RECORD);e.setSourceId(history.getLast().getId());e.setAlertLevel(candidate.level());e.setTitle("生长记录建议关注");e.setContent(candidate.message());e.setScheduledAt(time.now(c.getId()));e.setDedupKey(candidate.type()+":"+c.getId()+":"+YearMonth.from(time.today(c.getId()))+":"+candidate.level());alerts.createAndNotify(e);
  }
 }
 private void validate(Child c,GrowthRecordRequest r){if(r.measurementDate().isAfter(time.today(c.getId())))throw new BusinessException("不能记录未来日期");ages.calculate(c.getBirthday(),r.measurementDate());}
 private void copy(GrowthRecordRequest r,GrowthRecord e){e.setMeasurementDate(r.measurementDate());e.setHeightCm(r.heightCm());e.setWeightKg(r.weightKg());e.setBmi(calculator.bmi(r.heightCm(),r.weightKg()));e.setHeadCircumferenceCm(r.headCircumferenceCm());e.setWaistCircumferenceCm(r.waistCircumferenceCm());e.setBodyFatPercent(r.bodyFatPercent());e.setMeasurementSource(r.measurementSource());e.setMeasurementNote(r.measurementNote());e.setStatus("ACTIVE");}
}
