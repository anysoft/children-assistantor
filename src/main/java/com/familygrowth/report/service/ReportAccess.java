package com.familygrowth.report.service;
import com.familygrowth.member.service.ChildPermissionService;import com.familygrowth.member.enums.*;
import com.familygrowth.system.security.SecurityUtils;import com.familygrowth.common.exception.*;
import com.familygrowth.report.domain.ReportTypes.Section;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Service;import java.util.*;
@Service @RequiredArgsConstructor public class ReportAccess {
 private final ChildPermissionService permissions;private final ReportStore store;
 public void require(long child){permissions.require(child,ChildAction.VIEW_HEALTH);if(store.db.queryForObject("SELECT COUNT(*) FROM child WHERE id=? AND deleted=0 AND status='ACTIVE'",Integer.class,child)!=1)throw new ResourceNotFoundException("儿童",child);}
 public void manage(long child){require(child);permissions.require(child,ChildAction.MANAGE_DAILY);}
 public boolean section(long child,Section section){var member=permissions.find(SecurityUtils.currentUser().id(),child);if(member==null)return false;return actions(section).stream().allMatch(a->permissions.can(member.getMemberRole(),a));}
 public Set<ChildAction> actions(Section section){return switch(section){
 case GROWTH->Set.of(ChildAction.VIEW_GROWTH);case NUTRITION,MEALS->Set.of(ChildAction.VIEW_NUTRITION);case SLEEP->Set.of(ChildAction.VIEW_SLEEP);case ACTIVITY,SCREEN->Set.of(ChildAction.VIEW_ACTIVITY);
 case MEDICAL,MEDICATION->Set.of(ChildAction.VIEW_MEDICAL);case HEALTH->Set.of(ChildAction.VIEW_HEALTH);
 case PREVENTIVE->Set.of(ChildAction.VIEW_VACCINE,ChildAction.VIEW_VISION,ChildAction.VIEW_DENTAL,ChildAction.VIEW_PHYSICAL_EXAM);
 case VACCINATION->Set.of(ChildAction.VIEW_VACCINE);case VISION->Set.of(ChildAction.VIEW_VISION);case DENTAL->Set.of(ChildAction.VIEW_DENTAL);
 case DEVELOPMENT,BEHAVIOR,LEARNING->Set.of(ChildAction.VIEW_DEVELOPMENT,ChildAction.VIEW_BEHAVIOR,ChildAction.VIEW_LEARNING,ChildAction.VIEW_ASSESSMENT,ChildAction.VIEW_SCHOOL);
 case COURSE->Set.of(ChildAction.VIEW_COURSE);case PICKUP->Set.of(ChildAction.VIEW_PICKUP);case TASKS->Set.of(ChildAction.VIEW_DAILY,ChildAction.VIEW_MEDICAL,ChildAction.VIEW_DEVELOPMENT,ChildAction.VIEW_VACCINE);
 case TIMELINE,ALERTS,RECOMMENDATION->Set.of(ChildAction.VIEW_HEALTH,ChildAction.VIEW_MEDICAL,ChildAction.VIEW_DEVELOPMENT,ChildAction.VIEW_VACCINE,ChildAction.VIEW_VISION,ChildAction.VIEW_DENTAL);
 default->Set.of(ChildAction.VIEW_HEALTH);};}
}
