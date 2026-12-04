import { optionLabel, enumLabel } from './labels'
export type DevelopmentField={key:string;label:string;type:string;required:boolean;options?:string[]}
export type DevelopmentResource={name:string;path:string;label:string;dateField:string;timestamp:boolean;fields:DevelopmentField[]}
export const developmentResources:DevelopmentResource[]=[
  {
    "name": "MILESTONE",
    "path": "milestone-observations",
    "label": "能力里程碑",
    "dateField": "observedDate",
    "timestamp": false,
    "fields": [
      {
        "key": "milestoneId",
        "label": "能力条目",
        "type": "Long",
        "required": true
      },
      {
        "key": "observedDate",
        "label": "观察日期",
        "type": "LocalDate",
        "required": true
      },
      {
        "key": "observationStatus",
        "label": "观察状态",
        "type": "MilestoneStatus",
        "required": true,
        "options": [
          "NOT_OBSERVED",
          "EMERGING",
          "ACHIEVED",
          "NOT_APPLICABLE",
          "UNKNOWN"
        ]
      },
      {
        "key": "confidenceLevel",
        "label": "观察把握",
        "type": "Confidence",
        "required": true,
        "options": [
          "LOW",
          "MEDIUM",
          "HIGH"
        ]
      },
      {
        "key": "sourceType",
        "label": "观察来源",
        "type": "Source",
        "required": true,
        "options": [
          "PARENT",
          "GRANDPARENT",
          "TEACHER",
          "SCHOOL",
          "DOCTOR",
          "THERAPIST",
          "PROFESSIONAL_ASSESSMENT",
          "OTHER"
        ]
      },
      {
        "key": "publishToTimeline",
        "label": "分享到照护者时间轴",
        "type": "boolean",
        "required": false
      },
      {
        "key": "note",
        "label": "备注",
        "type": "String",
        "required": false
      }
    ]
  },
  {
    "name": "BEHAVIOR",
    "path": "behavior-observations",
    "label": "行为观察",
    "dateField": "observedAt",
    "timestamp": true,
    "fields": [
      {
        "key": "observedAt",
        "label": "观察时间（儿童时区）",
        "type": "LocalDateTime",
        "required": true
      },
      {
        "key": "behaviorCategory",
        "label": "行为类别",
        "type": "BehaviorCategory",
        "required": true,
        "options": [
          "FOCUS",
          "IMPULSIVITY",
          "PERSISTENCE",
          "FRUSTRATION",
          "COOPERATION",
          "INDEPENDENCE",
          "ROUTINE",
          "TRANSITION",
          "CONFLICT",
          "TANTRUM",
          "RULE_FOLLOWING",
          "OTHER"
        ]
      },
      {
        "key": "contextType",
        "label": "发生场景",
        "type": "Context",
        "required": true,
        "options": [
          "HOME",
          "SCHOOL",
          "COURSE",
          "SOCIAL",
          "MEAL",
          "BEDTIME",
          "HOMEWORK",
          "SPORT",
          "MEDICAL",
          "OTHER"
        ]
      },
      {
        "key": "intensityLevel",
        "label": "强度",
        "type": "Intensity",
        "required": true,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "MEDIUM",
          "HIGH"
        ]
      },
      {
        "key": "focusLevel",
        "label": "专注表现",
        "type": "Focus",
        "required": true,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "VARIABLE",
          "NORMAL",
          "GOOD"
        ]
      },
      {
        "key": "frequencyLevel",
        "label": "频率描述",
        "type": "String",
        "required": false
      },
      {
        "key": "durationMinutes",
        "label": "持续分钟（未知留空）",
        "type": "Integer",
        "required": false
      },
      {
        "key": "positiveBehavior",
        "label": "积极行为",
        "type": "boolean",
        "required": false
      },
      {
        "key": "description",
        "label": "具体观察",
        "type": "String",
        "required": false
      },
      {
        "key": "triggerText",
        "label": "发生前的情境",
        "type": "String",
        "required": false
      },
      {
        "key": "responseText",
        "label": "照护者回应",
        "type": "String",
        "required": false
      },
      {
        "key": "outcomeText",
        "label": "后续情况",
        "type": "String",
        "required": false
      },
      {
        "key": "sourceType",
        "label": "观察来源",
        "type": "Source",
        "required": true,
        "options": [
          "PARENT",
          "GRANDPARENT",
          "TEACHER",
          "SCHOOL",
          "DOCTOR",
          "THERAPIST",
          "PROFESSIONAL_ASSESSMENT",
          "OTHER"
        ]
      }
    ]
  },
  {
    "name": "EMOTION",
    "path": "emotion-observations",
    "label": "情绪记录",
    "dateField": "observedAt",
    "timestamp": true,
    "fields": [
      {
        "key": "observedAt",
        "label": "观察时间（儿童时区）",
        "type": "LocalDateTime",
        "required": true
      },
      {
        "key": "emotionType",
        "label": "情绪",
        "type": "EmotionType",
        "required": true,
        "options": [
          "HAPPY",
          "CALM",
          "EXCITED",
          "SAD",
          "ANGRY",
          "ANXIOUS",
          "FRUSTRATED",
          "FEARFUL",
          "IRRITABLE",
          "OTHER"
        ]
      },
      {
        "key": "intensityLevel",
        "label": "强度",
        "type": "Intensity",
        "required": true,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "MEDIUM",
          "HIGH"
        ]
      },
      {
        "key": "durationMinutes",
        "label": "持续分钟（未知留空）",
        "type": "Integer",
        "required": false
      },
      {
        "key": "contextType",
        "label": "发生场景",
        "type": "Context",
        "required": true,
        "options": [
          "HOME",
          "SCHOOL",
          "COURSE",
          "SOCIAL",
          "MEAL",
          "BEDTIME",
          "HOMEWORK",
          "SPORT",
          "MEDICAL",
          "OTHER"
        ]
      },
      {
        "key": "description",
        "label": "具体观察",
        "type": "String",
        "required": false
      },
      {
        "key": "copingMethod",
        "label": "应对方式",
        "type": "String",
        "required": false
      },
      {
        "key": "resolved",
        "label": "已缓解",
        "type": "boolean",
        "required": false
      },
      {
        "key": "sourceType",
        "label": "观察来源",
        "type": "Source",
        "required": true,
        "options": [
          "PARENT",
          "GRANDPARENT",
          "TEACHER",
          "SCHOOL",
          "DOCTOR",
          "THERAPIST",
          "PROFESSIONAL_ASSESSMENT",
          "OTHER"
        ]
      }
    ]
  },
  {
    "name": "SOCIAL",
    "path": "social-observations",
    "label": "社交观察",
    "dateField": "observedAt",
    "timestamp": true,
    "fields": [
      {
        "key": "observedAt",
        "label": "观察时间（儿童时区）",
        "type": "LocalDateTime",
        "required": true
      },
      {
        "key": "contextType",
        "label": "发生场景",
        "type": "Context",
        "required": true,
        "options": [
          "HOME",
          "SCHOOL",
          "COURSE",
          "SOCIAL",
          "MEAL",
          "BEDTIME",
          "HOMEWORK",
          "SPORT",
          "MEDICAL",
          "OTHER"
        ]
      },
      {
        "key": "interactionType",
        "label": "互动类型",
        "type": "Interaction",
        "required": true,
        "options": [
          "INITIATED_INTERACTION",
          "RESPONDED_INTERACTION",
          "COOPERATIVE_PLAY",
          "PARALLEL_PLAY",
          "GROUP_ACTIVITY",
          "CONFLICT",
          "SHARING",
          "HELPING",
          "OTHER"
        ]
      },
      {
        "key": "peerCount",
        "label": "同伴人数（未知留空）",
        "type": "Integer",
        "required": false
      },
      {
        "key": "engagementLevel",
        "label": "参与表现",
        "type": "Level",
        "required": true,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "VARIABLE",
          "NORMAL",
          "GOOD",
          "HIGH"
        ]
      },
      {
        "key": "description",
        "label": "具体观察",
        "type": "String",
        "required": false
      },
      {
        "key": "positive",
        "label": "积极互动",
        "type": "boolean",
        "required": false
      },
      {
        "key": "sourceType",
        "label": "观察来源",
        "type": "Source",
        "required": true,
        "options": [
          "PARENT",
          "GRANDPARENT",
          "TEACHER",
          "SCHOOL",
          "DOCTOR",
          "THERAPIST",
          "PROFESSIONAL_ASSESSMENT",
          "OTHER"
        ]
      }
    ]
  },
  {
    "name": "SCHOOL",
    "path": "school-profiles",
    "label": "学校档案",
    "dateField": "startDate",
    "timestamp": false,
    "fields": [
      {
        "key": "schoolName",
        "label": "学校名称",
        "type": "String",
        "required": true
      },
      {
        "key": "gradeLevel",
        "label": "年级",
        "type": "String",
        "required": true
      },
      {
        "key": "className",
        "label": "班级",
        "type": "String",
        "required": false
      },
      {
        "key": "schoolYear",
        "label": "学年",
        "type": "String",
        "required": true
      },
      {
        "key": "homeroomTeacher",
        "label": "班主任",
        "type": "String",
        "required": false
      },
      {
        "key": "startDate",
        "label": "开始日期",
        "type": "LocalDate",
        "required": true
      },
      {
        "key": "endDate",
        "label": "结束日期",
        "type": "LocalDate",
        "required": false
      },
      {
        "key": "courseId",
        "label": "关联课程 ID（可选）",
        "type": "Long",
        "required": false
      },
      {
        "key": "publishToTimeline",
        "label": "分享到照护者时间轴",
        "type": "boolean",
        "required": false
      }
    ]
  },
  {
    "name": "LEARNING_PROFILE",
    "path": "learning-profiles",
    "label": "学习画像",
    "dateField": "profileDate",
    "timestamp": false,
    "fields": [
      {
        "key": "profileDate",
        "label": "记录日期",
        "type": "LocalDate",
        "required": true
      },
      {
        "key": "schoolProfileId",
        "label": "关联学校档案",
        "type": "Long",
        "required": false
      },
      {
        "key": "learningStyleNote",
        "label": "学习方式观察",
        "type": "String",
        "required": false
      },
      {
        "key": "homeworkIndependenceLevel",
        "label": "作业独立性",
        "type": "Level",
        "required": false,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "VARIABLE",
          "NORMAL",
          "GOOD",
          "HIGH"
        ]
      },
      {
        "key": "attentionSpanMinutes",
        "label": "观察到的专注分钟",
        "type": "Integer",
        "required": false
      },
      {
        "key": "readingLevelNote",
        "label": "阅读情况",
        "type": "String",
        "required": false
      },
      {
        "key": "learningStrengthNote",
        "label": "学习优势",
        "type": "String",
        "required": false
      },
      {
        "key": "learningChallengeNote",
        "label": "需要支持的方面",
        "type": "String",
        "required": false
      }
    ]
  },
  {
    "name": "LEARNING",
    "path": "learning-observations",
    "label": "学习观察",
    "dateField": "observedAt",
    "timestamp": true,
    "fields": [
      {
        "key": "observedAt",
        "label": "观察时间（儿童时区）",
        "type": "LocalDateTime",
        "required": true
      },
      {
        "key": "subjectId",
        "label": "学科",
        "type": "Long",
        "required": false
      },
      {
        "key": "courseId",
        "label": "关联课程 ID（可选）",
        "type": "Long",
        "required": false
      },
      {
        "key": "activityType",
        "label": "学习活动",
        "type": "LearningActivity",
        "required": true,
        "options": [
          "READING",
          "WRITING",
          "HOMEWORK",
          "MATH_PRACTICE",
          "MEMORIZATION",
          "PROJECT",
          "CREATIVE",
          "MUSIC_PRACTICE",
          "OTHER"
        ]
      },
      {
        "key": "durationMinutes",
        "label": "持续分钟（未知留空）",
        "type": "Integer",
        "required": false
      },
      {
        "key": "focusLevel",
        "label": "专注表现",
        "type": "Focus",
        "required": true,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "VARIABLE",
          "NORMAL",
          "GOOD"
        ]
      },
      {
        "key": "independenceLevel",
        "label": "独立表现",
        "type": "Level",
        "required": true,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "VARIABLE",
          "NORMAL",
          "GOOD",
          "HIGH"
        ]
      },
      {
        "key": "completionStatus",
        "label": "完成情况",
        "type": "Completion",
        "required": true,
        "options": [
          "NOT_RECORDED",
          "NOT_STARTED",
          "IN_PROGRESS",
          "COMPLETED",
          "PARTIAL",
          "NOT_COMPLETED"
        ]
      },
      {
        "key": "difficultyLevel",
        "label": "难度体验",
        "type": "Level",
        "required": false,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "VARIABLE",
          "NORMAL",
          "GOOD",
          "HIGH"
        ]
      },
      {
        "key": "description",
        "label": "具体观察",
        "type": "String",
        "required": false
      },
      {
        "key": "sourceType",
        "label": "观察来源",
        "type": "Source",
        "required": true,
        "options": [
          "PARENT",
          "GRANDPARENT",
          "TEACHER",
          "SCHOOL",
          "DOCTOR",
          "THERAPIST",
          "PROFESSIONAL_ASSESSMENT",
          "OTHER"
        ]
      }
    ]
  },
  {
    "name": "SUBJECT_PROGRESS",
    "path": "subject-progress",
    "label": "学科进展",
    "dateField": "recordDate",
    "timestamp": false,
    "fields": [
      {
        "key": "subjectId",
        "label": "学科",
        "type": "Long",
        "required": true
      },
      {
        "key": "recordDate",
        "label": "记录日期",
        "type": "LocalDate",
        "required": true
      },
      {
        "key": "progressLevel",
        "label": "进展描述",
        "type": "Progress",
        "required": true,
        "options": [
          "NEEDS_SUPPORT",
          "DEVELOPING",
          "EXPECTED",
          "GOOD",
          "EXCELLENT",
          "UNKNOWN"
        ]
      },
      {
        "key": "scoreValue",
        "label": "原始成绩（未知留空）",
        "type": "BigDecimal",
        "required": false
      },
      {
        "key": "scoreScale",
        "label": "原评分体系 / 满分",
        "type": "String",
        "required": false
      },
      {
        "key": "rawScoreText",
        "label": "原成绩文本",
        "type": "String",
        "required": false
      },
      {
        "key": "teacherComment",
        "label": "教师原话",
        "type": "String",
        "required": false
      },
      {
        "key": "parentComment",
        "label": "家长观察",
        "type": "String",
        "required": false
      },
      {
        "key": "sourceType",
        "label": "观察来源",
        "type": "Source",
        "required": true,
        "options": [
          "PARENT",
          "GRANDPARENT",
          "TEACHER",
          "SCHOOL",
          "DOCTOR",
          "THERAPIST",
          "PROFESSIONAL_ASSESSMENT",
          "OTHER"
        ]
      }
    ]
  },
  {
    "name": "SCHOOL_ADAPTATION",
    "path": "school-adaptation",
    "label": "学校适应",
    "dateField": "recordDate",
    "timestamp": false,
    "fields": [
      {
        "key": "schoolProfileId",
        "label": "关联学校档案",
        "type": "Long",
        "required": false
      },
      {
        "key": "recordDate",
        "label": "记录日期",
        "type": "LocalDate",
        "required": true
      },
      {
        "key": "attendanceStatus",
        "label": "出勤",
        "type": "Attendance",
        "required": false,
        "options": [
          "NOT_RECORDED",
          "PRESENT",
          "ABSENT",
          "PARTIAL",
          "EXCUSED",
          "OTHER"
        ]
      },
      {
        "key": "schoolWillingnessLevel",
        "label": "上学意愿",
        "type": "Level",
        "required": false,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "VARIABLE",
          "NORMAL",
          "GOOD",
          "HIGH"
        ]
      },
      {
        "key": "peerRelationshipLevel",
        "label": "同伴关系",
        "type": "Level",
        "required": false,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "VARIABLE",
          "NORMAL",
          "GOOD",
          "HIGH"
        ]
      },
      {
        "key": "teacherRelationshipLevel",
        "label": "师生关系",
        "type": "Level",
        "required": false,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "VARIABLE",
          "NORMAL",
          "GOOD",
          "HIGH"
        ]
      },
      {
        "key": "classParticipationLevel",
        "label": "课堂参与",
        "type": "Level",
        "required": false,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "VARIABLE",
          "NORMAL",
          "GOOD",
          "HIGH"
        ]
      },
      {
        "key": "homeworkAdaptationLevel",
        "label": "作业适应",
        "type": "Level",
        "required": false,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "VARIABLE",
          "NORMAL",
          "GOOD",
          "HIGH"
        ]
      },
      {
        "key": "overallNote",
        "label": "具体情况",
        "type": "String",
        "required": false
      },
      {
        "key": "sourceType",
        "label": "观察来源",
        "type": "Source",
        "required": true,
        "options": [
          "PARENT",
          "GRANDPARENT",
          "TEACHER",
          "SCHOOL",
          "DOCTOR",
          "THERAPIST",
          "PROFESSIONAL_ASSESSMENT",
          "OTHER"
        ]
      }
    ]
  },
  {
    "name": "INTEREST",
    "path": "interests",
    "label": "兴趣与优势",
    "dateField": "startedDate",
    "timestamp": false,
    "fields": [
      {
        "key": "type",
        "label": "记录类型",
        "type": "InterestType",
        "required": true,
        "options": [
          "INTEREST",
          "STRENGTH",
          "TALENT",
          "PREFERENCE"
        ]
      },
      {
        "key": "category",
        "label": "领域",
        "type": "InterestCategory",
        "required": true,
        "options": [
          "SPORT",
          "MUSIC",
          "ART",
          "READING",
          "SCIENCE",
          "MATH",
          "LANGUAGE",
          "BUILDING",
          "CODING",
          "SOCIAL",
          "NATURE",
          "OTHER"
        ]
      },
      {
        "key": "name",
        "label": "名称",
        "type": "String",
        "required": true
      },
      {
        "key": "interestLevel",
        "label": "兴趣表现",
        "type": "Level",
        "required": false,
        "options": [
          "NOT_RECORDED",
          "LOW",
          "VARIABLE",
          "NORMAL",
          "GOOD",
          "HIGH"
        ]
      },
      {
        "key": "proficiencyLevel",
        "label": "熟练程度描述",
        "type": "String",
        "required": false
      },
      {
        "key": "startedDate",
        "label": "开始日期（未知留空）",
        "type": "LocalDate",
        "required": false
      },
      {
        "key": "active",
        "label": "目前仍在持续",
        "type": "boolean",
        "required": false
      },
      {
        "key": "description",
        "label": "具体观察",
        "type": "String",
        "required": false
      },
      {
        "key": "courseId",
        "label": "关联课程 ID（可选）",
        "type": "Long",
        "required": false
      },
      {
        "key": "publishToTimeline",
        "label": "分享到照护者时间轴",
        "type": "boolean",
        "required": false
      }
    ]
  },
  {
    "name": "ASSESSMENT",
    "path": "development-assessments",
    "label": "专业评估",
    "dateField": "assessmentDate",
    "timestamp": false,
    "fields": [
      {
        "key": "assessmentDate",
        "label": "评估日期",
        "type": "LocalDate",
        "required": true
      },
      {
        "key": "assessmentType",
        "label": "评估类型",
        "type": "AssessmentType",
        "required": true,
        "options": [
          "DEVELOPMENT",
          "BEHAVIOR",
          "LEARNING",
          "SCHOOL_SCREENING",
          "OTHER"
        ]
      },
      {
        "key": "assessmentName",
        "label": "评估名称",
        "type": "String",
        "required": true
      },
      {
        "key": "standardCode",
        "label": "工具 / 标准代码",
        "type": "String",
        "required": false
      },
      {
        "key": "standardVersion",
        "label": "工具 / 标准版本",
        "type": "String",
        "required": false
      },
      {
        "key": "sourceName",
        "label": "报告来源",
        "type": "String",
        "required": true
      },
      {
        "key": "sourceUrl",
        "label": "来源链接",
        "type": "String",
        "required": false
      },
      {
        "key": "institutionName",
        "label": "评估机构",
        "type": "String",
        "required": false
      },
      {
        "key": "professionalName",
        "label": "专业人员",
        "type": "String",
        "required": false
      },
      {
        "key": "rawScore",
        "label": "原始分",
        "type": "BigDecimal",
        "required": false
      },
      {
        "key": "standardScore",
        "label": "报告标准分",
        "type": "BigDecimal",
        "required": false
      },
      {
        "key": "percentile",
        "label": "报告百分位（0–100）",
        "type": "BigDecimal",
        "required": false
      },
      {
        "key": "resultSummary",
        "label": "原报告结果摘要",
        "type": "String",
        "required": false
      },
      {
        "key": "recommendation",
        "label": "原报告建议",
        "type": "String",
        "required": false
      },
      {
        "key": "sourceType",
        "label": "观察来源",
        "type": "Source",
        "required": true,
        "options": [
          "PARENT",
          "GRANDPARENT",
          "TEACHER",
          "SCHOOL",
          "DOCTOR",
          "THERAPIST",
          "PROFESSIONAL_ASSESSMENT",
          "OTHER"
        ]
      },
      {
        "key": "medicalVisitId",
        "label": "关联就诊 ID（可选）",
        "type": "Long",
        "required": false
      },
      {
        "key": "physicalExamId",
        "label": "关联体检 ID（可选）",
        "type": "Long",
        "required": false
      },
      {
        "key": "nextFollowupDate",
        "label": "报告指定复查日期",
        "type": "LocalDate",
        "required": false
      },
      {
        "key": "publishToTimeline",
        "label": "分享到照护者时间轴",
        "type": "boolean",
        "required": false
      }
    ]
  }
]
export const developmentLabels:Record<string,string>={PARENT:'家长',GRANDPARENT:'祖辈',TEACHER:'教师',SCHOOL:'学校',DOCTOR:'医生',THERAPIST:'治疗师',PROFESSIONAL_ASSESSMENT:'专业评估',OTHER:'其他',NOT_OBSERVED:'尚未观察',EMERGING:'正在出现',ACHIEVED:'已观察到达成',NOT_APPLICABLE:'明确不适用',UNKNOWN:'不确定',NOT_RECORDED:'未记录',LOW:'较低',MEDIUM:'中等',HIGH:'较高',VARIABLE:'有变化',NORMAL:'一般',GOOD:'良好',HOME:'家庭',COURSE:'课程',SOCIAL:'社交',MEAL:'用餐',BEDTIME:'睡前',HOMEWORK:'作业',SPORT:'运动',MEDICAL:'就医',HAPPY:'开心',CALM:'平静',EXCITED:'兴奋',SAD:'难过',ANGRY:'生气',ANXIOUS:'担心',FRUSTRATED:'受挫',FEARFUL:'害怕',IRRITABLE:'烦躁',FOCUS:'专注',COOPERATION:'合作',INDEPENDENCE:'独立',PERSISTENCE:'坚持',IMPULSIVITY:'冲动行为',FRUSTRATION:'受挫应对',ROUTINE:'日常安排',TRANSITION:'活动切换',CONFLICT:'冲突',TANTRUM:'强烈情绪表达',RULE_FOLLOWING:'遵守约定',INTEREST:'兴趣',STRENGTH:'优势',TALENT:'特长记录',PREFERENCE:'偏好',READING:'阅读',WRITING:'书写',MATH_PRACTICE:'数学练习',MEMORIZATION:'记忆练习',PROJECT:'项目活动',CREATIVE:'创作',MUSIC_PRACTICE:'音乐练习',NOT_STARTED:'未开始',IN_PROGRESS:'进行中',COMPLETED:'已完成',PARTIAL:'部分完成',NOT_COMPLETED:'未完成',NEEDS_SUPPORT:'需要支持',DEVELOPING:'发展中',EXPECTED:'符合观察者预期',EXCELLENT:'表现突出',PRESENT:'出勤',ABSENT:'缺勤',EXCUSED:'请假',DEVELOPMENT:'发育',BEHAVIOR:'行为',LEARNING:'学习',SCHOOL_SCREENING:'学校筛查'}
Object.assign(developmentLabels,{INITIATED_INTERACTION:'主动互动',RESPONDED_INTERACTION:'回应互动',COOPERATIVE_PLAY:'合作游戏',PARALLEL_PLAY:'平行游戏',GROUP_ACTIVITY:'集体活动',SHARING:'分享',HELPING:'帮助',MUSIC:'音乐',ART:'艺术',SCIENCE:'科学',MATH:'数学',LANGUAGE:'语言',BUILDING:'搭建',CODING:'编程',NATURE:'自然'})
export function developmentLabel(value: unknown) {
  if (value == null) return enumLabel('NOT_RECORDED')
  const key = String(value)
  return developmentLabels[key] ? optionLabel(key, developmentLabels[key]) : enumLabel(key)
}
