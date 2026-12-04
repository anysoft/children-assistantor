package com.familygrowth.notification.service;
import com.familygrowth.member.service.ChildPermissionService;
import com.familygrowth.member.enums.*;
import com.familygrowth.notification.domain.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.*;
import static com.familygrowth.notification.domain.NotificationTypes.*;
import static com.familygrowth.notification.service.NotificationStore.*;
@Service @RequiredArgsConstructor
public class NotificationRecipientResolver {
 private final NotificationStore store;private final ChildPermissionService permissions;
 public record Recipient(long userId,String role){}
 public boolean allowed(long user,Long child,Category category,Privacy privacy){
  if(store.db.queryForObject("SELECT COUNT(*) FROM sys_user WHERE id=? AND deleted=0 AND status='ACTIVE'",Integer.class,user)!=1)return false;
  if(child==null)return true;if(store.db.queryForObject("SELECT COUNT(*) FROM child WHERE id=? AND deleted=0 AND status='ACTIVE'",Integer.class,child)!=1)return false;
  var member=permissions.find(user,child);if(member==null)return false;
  if(privacy.ordinal()>=Privacy.SENSITIVE.ordinal()&&!Set.of(ChildMemberRole.CHILD_OWNER,ChildMemberRole.CHILD_ADMIN,ChildMemberRole.GUARDIAN).contains(member.getMemberRole()))return false;
  ChildAction action=switch(category){case PICKUP->ChildAction.VIEW_PICKUP;case COURSE->ChildAction.VIEW_COURSE;case MEDICAL,MEDICATION->ChildAction.VIEW_MEDICAL;case DEVELOPMENT,LEARNING->ChildAction.VIEW_DEVELOPMENT;case VACCINE->ChildAction.VIEW_VACCINE;case VISION->ChildAction.VIEW_VISION;case DENTAL->ChildAction.VIEW_DENTAL;case PHYSICAL_EXAM->ChildAction.VIEW_PHYSICAL_EXAM;case HEALTH->ChildAction.VIEW_HEALTH;case GROWTH->ChildAction.VIEW_GROWTH;case NUTRITION->ChildAction.VIEW_NUTRITION;case SLEEP->ChildAction.VIEW_SLEEP;case ACTIVITY->ChildAction.VIEW_ACTIVITY;case DAILY,TASK->ChildAction.VIEW_DAILY;default->ChildAction.VIEW_ALERT;};return permissions.can(member.getMemberRole(),action);
 }
 public List<Recipient> resolve(NotificationRequest request,Privacy privacy){Set<Long> users=new LinkedHashSet<>();switch(request.recipientPolicy()){
  case EVENT_ACTOR->{if(request.actorId()!=null)users.add(request.actorId());}case ASSIGNED_USER->{if(request.assignedUserId()!=null)users.add(request.assignedUserId());}
  case SPECIFIC_USERS->{if(request.specificUserIds()!=null){if(request.specificUserIds().size()>100)throw new IllegalArgumentException("Too many recipients");users.addAll(request.specificUserIds());}}
  default->{if(request.childId()!=null){for(var m:store.rows("SELECT user_id,member_role FROM child_member WHERE child_id=? AND status='ACTIVE' AND deleted=0",request.childId())){String role=(String)m.get("memberRole");boolean match=switch(request.recipientPolicy()){case CHILD_OWNER->role.equals("CHILD_OWNER");case CHILD_ADMINS->Set.of("CHILD_OWNER","CHILD_ADMIN").contains(role);case GUARDIANS->role.equals("GUARDIAN");case ALL_AUTHORIZED_GUARDIANS->Set.of("CHILD_OWNER","CHILD_ADMIN","GUARDIAN").contains(role);default->false;};if(match)users.add(id(m,"userId"));}}}
  }return users.stream().filter(Objects::nonNull).filter(user->allowed(user,request.childId(),request.category(),privacy)).map(user->{var m=request.childId()==null?null:permissions.find(user,request.childId());return new Recipient(user,m==null?null:m.getMemberRole().name());}).toList();
 }
 public static Privacy minimumPrivacy(Category category){return switch(category){case MEDICAL,MEDICATION,DEVELOPMENT,LEARNING->Privacy.HIGHLY_SENSITIVE;case HEALTH,GROWTH,NUTRITION,SLEEP,ACTIVITY,VACCINE,VISION,DENTAL,PHYSICAL_EXAM->Privacy.SENSITIVE;default->Privacy.NORMAL;};}
}
