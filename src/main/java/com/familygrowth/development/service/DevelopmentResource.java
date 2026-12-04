package com.familygrowth.development.service;
import com.familygrowth.development.dto.DevelopmentDtos.*;
import com.familygrowth.member.enums.ChildAction;
import java.util.*;

/** Private, compile-time identifiers only; no request-supplied SQL identifiers. */
public enum DevelopmentResource {
 MILESTONE("milestone-observations","child_milestone_observation",ChildAction.VIEW_DEVELOPMENT,ChildAction.EDIT_DEVELOPMENT,"observedDate",false,MilestoneRequest.class),
 BEHAVIOR("behavior-observations","child_behavior_observation",ChildAction.VIEW_BEHAVIOR,ChildAction.EDIT_BEHAVIOR,"observedAt",true,BehaviorRequest.class),
 EMOTION("emotion-observations","child_emotion_observation",ChildAction.VIEW_BEHAVIOR,ChildAction.EDIT_BEHAVIOR,"observedAt",true,EmotionRequest.class),
 SOCIAL("social-observations","child_social_observation",ChildAction.VIEW_DEVELOPMENT,ChildAction.EDIT_DEVELOPMENT,"observedAt",true,SocialRequest.class),
 SCHOOL("school-profiles","child_school_profile",ChildAction.VIEW_SCHOOL,ChildAction.EDIT_SCHOOL,"startDate",false,SchoolRequest.class),
 LEARNING_PROFILE("learning-profiles","child_learning_profile",ChildAction.VIEW_LEARNING,ChildAction.EDIT_LEARNING,"profileDate",false,LearningProfileRequest.class),
 LEARNING("learning-observations","child_learning_observation",ChildAction.VIEW_LEARNING,ChildAction.EDIT_LEARNING,"observedAt",true,LearningRequest.class),
 SUBJECT_PROGRESS("subject-progress","child_subject_progress",ChildAction.VIEW_LEARNING,ChildAction.EDIT_LEARNING,"recordDate",false,SubjectProgressRequest.class),
 SCHOOL_ADAPTATION("school-adaptation","child_school_adaptation_record",ChildAction.VIEW_SCHOOL,ChildAction.EDIT_SCHOOL,"recordDate",false,SchoolAdaptationRequest.class),
 INTEREST("interests","child_interest_strength",ChildAction.VIEW_DEVELOPMENT,ChildAction.EDIT_DEVELOPMENT,"startedDate",false,InterestRequest.class),
 ASSESSMENT("development-assessments","child_development_assessment",ChildAction.VIEW_ASSESSMENT,ChildAction.EDIT_ASSESSMENT,"assessmentDate",false,AssessmentRequest.class);
 public final String path,table,dateField;public final ChildAction read,write;public final boolean timestamp;public final Class<?> requestType;
 DevelopmentResource(String path,String table,ChildAction read,ChildAction write,String dateField,boolean timestamp,Class<?> requestType){this.path=path;this.table=table;this.read=read;this.write=write;this.dateField=dateField;this.timestamp=timestamp;this.requestType=requestType;}
 public static String column(String key){return key.replaceAll("([a-z0-9])([A-Z])","$1_$2").toLowerCase(Locale.ROOT);}
}
