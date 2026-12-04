package com.familygrowth.development.service;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.familygrowth.common.exception.*;
import com.familygrowth.development.dto.DevelopmentReferenceDtos.*;
import com.familygrowth.member.enums.ChildAction;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.system.audit.service.AuditService;
import com.familygrowth.system.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.validation.annotation.Validated;
import java.net.URI;
import java.util.*;

@Service @Validated @RequiredArgsConstructor
public class DevelopmentReferenceService {
 private final JdbcTemplate db;private final ChildPermissionService permissions;private final AuditService audit;private final DevelopmentRecordService records;
 public Map<String,Object> definitions(long childId){permissions.require(childId,ChildAction.VIEW_DEVELOPMENT);return dictionaries();}
 @PreAuthorize("hasAuthority('DEVELOPMENT_STANDARD_MANAGE')") public Map<String,Object> adminDefinitions(){return dictionaries();}
 private Map<String,Object> dictionaries(){return Map.of("domains",records.rows("SELECT * FROM development_domain_definition WHERE status='ACTIVE' ORDER BY sort_order,id"),"subjects",records.rows("SELECT * FROM subject_definition WHERE status='ACTIVE' ORDER BY id"),"standards",records.rows("SELECT * FROM development_reference_standard WHERE status='PUBLISHED' ORDER BY created_at DESC,id DESC"));}
 @PreAuthorize("hasAuthority('DEVELOPMENT_STANDARD_MANAGE')") @Transactional
 public Map<String,Object> createDomain(@Valid DomainRequest r){if(r.applicableAgeMinMonths()!=null&&r.applicableAgeMaxMonths()!=null&&r.applicableAgeMaxMonths()<r.applicableAgeMinMonths())throw new BusinessException("领域年龄范围无效");long id=IdWorker.getId();db.update("INSERT INTO development_domain_definition(id,domain_code,name_cn,name_en,applicable_age_min_months,applicable_age_max_months,description,sort_order) VALUES(?,?,?,?,?,?,?,?)",id,r.domainCode(),r.nameCn(),r.nameEn(),r.applicableAgeMinMonths(),r.applicableAgeMaxMonths(),r.description(),r.sortOrder());audit.record("CREATE_DEVELOPMENT_DOMAIN","DEVELOPMENT_DOMAIN",id,null,"definition");return records.rows("SELECT * FROM development_domain_definition WHERE id=?",id).getFirst();}
 @PreAuthorize("hasAuthority('DEVELOPMENT_STANDARD_MANAGE')") @Transactional
 public Map<String,Object> createSubject(@Valid SubjectRequest r){long id=IdWorker.getId();db.update("INSERT INTO subject_definition(id,subject_code,name_cn,description) VALUES(?,?,?,?)",id,r.subjectCode(),r.nameCn(),r.description());audit.record("CREATE_SUBJECT","SUBJECT_DEFINITION",id,null,"definition");return records.rows("SELECT * FROM subject_definition WHERE id=?",id).getFirst();}
 @PreAuthorize("hasAuthority('DEVELOPMENT_STANDARD_MANAGE')") @Transactional
 public Map<String,Object> publish(@Valid StandardImport r){
  validateUrl(r.sourceUrl());Set<String> codes=new HashSet<>();
  for(var m:r.milestones()){if(!codes.add(m.milestoneCode())||m.applicableAgeMaxMonths()<m.applicableAgeMinMonths())throw new BusinessException("里程碑编码重复或年龄范围无效");if(db.queryForObject("SELECT COUNT(*) FROM development_domain_definition WHERE id=? AND status='ACTIVE'",Integer.class,m.domainId())!=1)throw new BusinessException("里程碑领域不存在");}
  long id=IdWorker.getId();db.update("INSERT INTO development_reference_standard(id,standard_code,standard_name,organization,version,source_name,source_url,license_note,effective_date,source_verified,verified_by,verified_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,UTC_TIMESTAMP(3))",id,r.standardCode(),r.standardName(),r.organization(),r.version(),r.sourceName(),r.sourceUrl(),r.licenseNote(),r.effectiveDate(),r.sourceVerified(),SecurityUtils.currentUser().id());
  for(var m:r.milestones())db.update("INSERT INTO development_milestone_definition(id,milestone_code,domain_id,name_cn,name_en,description,applicable_age_min_months,applicable_age_max_months,reference_standard_id,sort_order) VALUES(?,?,?,?,?,?,?,?,?,?)",IdWorker.getId(),m.milestoneCode(),m.domainId(),m.nameCn(),m.nameEn(),m.description(),m.applicableAgeMinMonths(),m.applicableAgeMaxMonths(),id,m.sortOrder());
  audit.record("PUBLISH_DEVELOPMENT_STANDARD","DEVELOPMENT_STANDARD",id,null,"version="+r.version()+"; explicit source verification");return records.rows("SELECT * FROM development_reference_standard WHERE id=?",id).getFirst();
 }
 @PreAuthorize("hasAuthority('DEVELOPMENT_STANDARD_MANAGE')") public List<Map<String,Object>> adminMilestones(long standardId){return records.rows("SELECT * FROM development_milestone_definition WHERE reference_standard_id=? AND status='ACTIVE' ORDER BY sort_order,id",standardId);}
 public Map<String,Object> setting(long childId){permissions.require(childId,ChildAction.VIEW_DEVELOPMENT);return settingInternal(childId);}
 Map<String,Object> settingInternal(long childId){var rows=records.rows("SELECT * FROM child_development_setting WHERE child_id=?",childId);return rows.isEmpty()?null:rows.getFirst();}
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public Map<String,Object> saveSetting(long childId,@Valid SettingRequest r){permissions.require(childId,ChildAction.EDIT_DEVELOPMENT);if(db.queryForList("SELECT id FROM child WHERE id=? AND deleted=0 FOR UPDATE",Long.class,childId).isEmpty())throw new ResourceNotFoundException("儿童",childId);permissions.require(childId,ChildAction.EDIT_DEVELOPMENT);
  if(r.referenceStandardId()!=null&&db.queryForObject("SELECT COUNT(*) FROM development_reference_standard WHERE id=? AND status='PUBLISHED'",Integer.class,r.referenceStandardId())!=1)throw new BusinessException("请选择已发布的来源版本");
  db.update("INSERT INTO child_development_setting(child_id,reference_standard_id,reminders_enabled,milestone_timeline_default,minimum_observation_days,repeated_pattern_count,updated_by) VALUES(?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE reference_standard_id=VALUES(reference_standard_id),reminders_enabled=VALUES(reminders_enabled),milestone_timeline_default=VALUES(milestone_timeline_default),minimum_observation_days=VALUES(minimum_observation_days),repeated_pattern_count=VALUES(repeated_pattern_count),updated_by=VALUES(updated_by),updated_at=UTC_TIMESTAMP(3)",childId,r.referenceStandardId(),r.remindersEnabled(),r.milestoneTimelineDefault(),r.minimumObservationDays(),r.repeatedPatternCount(),SecurityUtils.currentUser().id());audit.record("UPDATE_DEVELOPMENT_SETTING","CHILD_DEVELOPMENT_SETTING",childId,childId,"family selected settings");return settingInternal(childId);
 }
 static void validateUrl(String value){try{URI uri=URI.create(value);if(!Set.of("http","https").contains(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null)throw new IllegalArgumentException();}catch(IllegalArgumentException e){throw new BusinessException("来源必须是有效 HTTP/HTTPS URL");}}
}
