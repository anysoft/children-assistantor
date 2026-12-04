package com.familygrowth.development.dto;
import jakarta.validation.constraints.*;
import java.time.*;
import java.math.BigDecimal;

/** Typed request contracts; core observations are never stored as arbitrary JSON. */
public final class DevelopmentDtos {
 private DevelopmentDtos() {}
 public enum MilestoneStatus { NOT_OBSERVED,EMERGING,ACHIEVED,NOT_APPLICABLE,UNKNOWN }
 public enum Confidence { LOW,MEDIUM,HIGH }
 public enum Source { PARENT,GRANDPARENT,TEACHER,SCHOOL,DOCTOR,THERAPIST,PROFESSIONAL_ASSESSMENT,OTHER }
 public enum BehaviorCategory { FOCUS,IMPULSIVITY,PERSISTENCE,FRUSTRATION,COOPERATION,INDEPENDENCE,ROUTINE,TRANSITION,CONFLICT,TANTRUM,RULE_FOLLOWING,OTHER }
 public enum Context { HOME,SCHOOL,COURSE,SOCIAL,MEAL,BEDTIME,HOMEWORK,SPORT,MEDICAL,OTHER }
 public enum Intensity { NOT_RECORDED,LOW,MEDIUM,HIGH }
 public enum Focus { NOT_RECORDED,LOW,VARIABLE,NORMAL,GOOD }
 public enum Level { NOT_RECORDED,LOW,VARIABLE,NORMAL,GOOD,HIGH }
 public enum EmotionType { HAPPY,CALM,EXCITED,SAD,ANGRY,ANXIOUS,FRUSTRATED,FEARFUL,IRRITABLE,OTHER }
 public enum Interaction { INITIATED_INTERACTION,RESPONDED_INTERACTION,COOPERATIVE_PLAY,PARALLEL_PLAY,GROUP_ACTIVITY,CONFLICT,SHARING,HELPING,OTHER }
 public enum LearningActivity { READING,WRITING,HOMEWORK,MATH_PRACTICE,MEMORIZATION,PROJECT,CREATIVE,MUSIC_PRACTICE,OTHER }
 public enum Completion { NOT_RECORDED,NOT_STARTED,IN_PROGRESS,COMPLETED,PARTIAL,NOT_COMPLETED }
 public enum Progress { NEEDS_SUPPORT,DEVELOPING,EXPECTED,GOOD,EXCELLENT,UNKNOWN }
 public enum Attendance { NOT_RECORDED,PRESENT,ABSENT,PARTIAL,EXCUSED,OTHER }
 public enum InterestType { INTEREST,STRENGTH,TALENT,PREFERENCE }
 public enum InterestCategory { SPORT,MUSIC,ART,READING,SCIENCE,MATH,LANGUAGE,BUILDING,CODING,SOCIAL,NATURE,OTHER }
 public enum AssessmentType { DEVELOPMENT,BEHAVIOR,LEARNING,SCHOOL_SCREENING,OTHER }
 public record MilestoneRequest(
  @NotNull @Positive Long milestoneId,
  @NotNull LocalDate observedDate,
  @NotNull MilestoneStatus observationStatus,
  @NotNull Confidence confidenceLevel,
  @NotNull Source sourceType,
   Boolean publishToTimeline,
  @Size(max=2000) String note) {}
 public record BehaviorRequest(
  @NotNull LocalDateTime observedAt,
  @NotNull BehaviorCategory behaviorCategory,
  @NotNull Context contextType,
  @NotNull Intensity intensityLevel,
  @NotNull Focus focusLevel,
  @Size(max=100) String frequencyLevel,
  @Min(0) @Max(1440) Integer durationMinutes,
   boolean positiveBehavior,
  @Size(max=2000) String description,
  @Size(max=2000) String triggerText,
  @Size(max=2000) String responseText,
  @Size(max=2000) String outcomeText,
  @NotNull Source sourceType) {}
 public record EmotionRequest(
  @NotNull LocalDateTime observedAt,
  @NotNull EmotionType emotionType,
  @NotNull Intensity intensityLevel,
  @Min(0) @Max(1440) Integer durationMinutes,
  @NotNull Context contextType,
  @Size(max=2000) String description,
  @Size(max=1000) String copingMethod,
   boolean resolved,
  @NotNull Source sourceType) {}
 public record SocialRequest(
  @NotNull LocalDateTime observedAt,
  @NotNull Context contextType,
  @NotNull Interaction interactionType,
  @Min(0) @Max(10000) Integer peerCount,
  @NotNull Level engagementLevel,
  @Size(max=2000) String description,
   boolean positive,
  @NotNull Source sourceType) {}
 public record SchoolRequest(
  @NotBlank @Size(max=200) String schoolName,
  @NotBlank @Size(max=100) String gradeLevel,
  @Size(max=100) String className,
  @NotBlank @Size(max=100) String schoolYear,
  @Size(max=100) String homeroomTeacher,
  @NotNull LocalDate startDate,
   LocalDate endDate,
  @Positive Long courseId,
   boolean publishToTimeline) {}
 public record LearningProfileRequest(
  @NotNull LocalDate profileDate,
  @Positive Long schoolProfileId,
  @Size(max=2000) String learningStyleNote,
   Level homeworkIndependenceLevel,
  @Min(0) @Max(1440) Integer attentionSpanMinutes,
  @Size(max=2000) String readingLevelNote,
  @Size(max=2000) String learningStrengthNote,
  @Size(max=2000) String learningChallengeNote) {}
 public record LearningRequest(
  @NotNull LocalDateTime observedAt,
  @Positive Long subjectId,
  @Positive Long courseId,
  @NotNull LearningActivity activityType,
  @Min(0) @Max(1440) Integer durationMinutes,
  @NotNull Focus focusLevel,
  @NotNull Level independenceLevel,
  @NotNull Completion completionStatus,
   Level difficultyLevel,
  @Size(max=2000) String description,
  @NotNull Source sourceType) {}
 public record SubjectProgressRequest(
  @NotNull @Positive Long subjectId,
  @NotNull LocalDate recordDate,
  @NotNull Progress progressLevel,
  @Digits(integer=10,fraction=4) BigDecimal scoreValue,
  @Size(max=100) String scoreScale,
  @Size(max=200) String rawScoreText,
  @Size(max=2000) String teacherComment,
  @Size(max=2000) String parentComment,
  @NotNull Source sourceType) {}
 public record SchoolAdaptationRequest(
  @Positive Long schoolProfileId,
  @NotNull LocalDate recordDate,
   Attendance attendanceStatus,
   Level schoolWillingnessLevel,
   Level peerRelationshipLevel,
   Level teacherRelationshipLevel,
   Level classParticipationLevel,
   Level homeworkAdaptationLevel,
  @Size(max=2000) String overallNote,
  @NotNull Source sourceType) {}
 public record InterestRequest(
  @NotNull InterestType type,
  @NotNull InterestCategory category,
  @NotBlank @Size(max=200) String name,
   Level interestLevel,
  @Size(max=200) String proficiencyLevel,
   LocalDate startedDate,
   boolean active,
  @Size(max=2000) String description,
  @Positive Long courseId,
   boolean publishToTimeline) {}
 public record AssessmentRequest(
  @NotNull LocalDate assessmentDate,
  @NotNull AssessmentType assessmentType,
  @NotBlank @Size(max=200) String assessmentName,
  @Size(max=100) String standardCode,
  @Size(max=100) String standardVersion,
  @NotBlank @Size(max=300) String sourceName,
  @Size(max=2000) String sourceUrl,
  @Size(max=200) String institutionName,
  @Size(max=200) String professionalName,
  @Digits(integer=10,fraction=4) BigDecimal rawScore,
  @Digits(integer=10,fraction=4) BigDecimal standardScore,
  @DecimalMin("0") @DecimalMax("100") BigDecimal percentile,
  @Size(max=4000) String resultSummary,
  @Size(max=4000) String recommendation,
  @NotNull Source sourceType,
  @Positive Long medicalVisitId,
  @Positive Long physicalExamId,
   LocalDate nextFollowupDate,
   boolean publishToTimeline) {}
 public record DomainScoreRequest(@NotNull @Positive Long domainId,@Digits(integer=10,fraction=4) BigDecimal rawScore,@Digits(integer=10,fraction=4) BigDecimal standardScore,@DecimalMin("0") @DecimalMax("100") BigDecimal percentile,@Size(max=200) String levelText,@Size(max=2000) String remark) {}
}
