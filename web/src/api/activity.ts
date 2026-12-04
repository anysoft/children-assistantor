import {api} from './http'
import type {PageResponse} from '@/types'
export type TargetType='TOTAL_ACTIVITY'|'EXERCISE'|'MVPA'|'OUTDOOR'|'SCREEN_MAX'
export interface ActivityType{id:EntityId;activityCode:string;nameCn:string;nameEn?:string;category:string;defaultIntensity:string;isExerciseDefault:boolean;isOutdoorDefault:boolean;isMvpaDefault:boolean;isBoneStrengtheningDefault:boolean;description?:string;icon?:string;sortOrder:number;status:string}
export interface ActivitySession{id:EntityId;childId:EntityId;activityTypeId:EntityId;activityTypeName:string;activityDate:string;timezone:string;startedAt?:string;endedAt?:string;durationMinutes:number;intensityLevel:string;isExercise:boolean;isOutdoor:boolean;isMvpa:boolean;locationText?:string;remark?:string;dataQuality:string;sourceType:string}
export interface ScreenSession{id:EntityId;childId:EntityId;screenDate:string;timezone:string;deviceType:string;usageType:string;startedAt?:string;endedAt?:string;durationMinutes:number;isEducational:boolean;isBackgroundScreen:boolean;reportedZero:boolean;remark?:string;dataQuality:string}
export interface ActivityDaily{summaryDate:string;totalActivityMinutes?:number;exerciseMinutes?:number;mvpaMinutes?:number;vigorousMinutes?:number;outdoorMinutes?:number;screenMinutes?:number;educationalScreenMinutes?:number;backgroundScreenMinutes?:number;activitySessionCount:number;screenSessionCount:number;activityContainsEstimates:boolean;screenContainsEstimates:boolean;calculationStatus:string}
export interface ActivityTarget{id:EntityId;childId:EntityId;targetType:TargetType;targetValueMinutes:number;validFrom:string;validTo?:string;sourceType:string;remark?:string}
export interface ActivityReference{supported:boolean;reason?:string;standard?:{id:EntityId;name:string;standardCode:string;standardVersion:string;source:string;retrievedAt:string};range?:{recommendedActivityMinutes?:number;recommendedMvpaMinutes?:number;recommendedOutdoorMinutes?:number;recommendedScreenMaxMinutes?:number;mvpaBasis:string;note?:string}}
export interface ActivitySetting{screenReminderEnabled:boolean;outdoorReminderEnabled:boolean;trendAlertEnabled:boolean;screenWarningPercent:number;outdoorRemindTime:string}
export interface ActivityDay{childLocalDate:string;timezone:string;date:string;summary?:ActivityDaily;activities:ActivitySession[];screenSessions:ScreenSession[];targets:ActivityTarget[];reference:ActivityReference}
export interface Metric{average?:number;sampleDays:number}
export interface Attainment{metDays:number;sampleDays:number;rate?:number}
export interface TypeCount{activityTypeId:EntityId;name:string;sessions:number}
export interface ActivityWeek{from:string;to:string;validActivityDays:number;validScreenDays:number;averageExerciseMinutes:Metric;averageMvpaMinutes:Metric;averageOutdoorMinutes:Metric;averageScreenMinutes:Metric;targetAttainment:Record<TargetType,Attainment>;activityTypes:TypeCount[];activityDiversityCount:number;outdoorDays:number;screenOverTargetDays:number}
export interface ActivityTrend{from:string;to:string;points:{date:string;summary?:ActivityDaily;validActivity:boolean;validScreen:boolean;targets:Partial<Record<TargetType,ActivityTarget>>;targetMet:Partial<Record<TargetType,boolean>>;reference:ActivityReference}[];validActivityDays:number;validScreenDays:number;activityCoverage:number;screenCoverage:number;averageActivityMinutes:Metric;averageExerciseMinutes:Metric;averageMvpaMinutes:Metric;averageOutdoorMinutes:Metric;averageScreenMinutes:Metric;targetAttainment:Record<TargetType,Attainment>;weeks:ActivityWeek[];activityTypes:TypeCount[];activityDiversityCount:number;weekdayOutdoorMinutes:Metric;weekendOutdoorMinutes:Metric;weekdayScreenMinutes:Metric;weekendScreenMinutes:Metric;longestLowActivityStreak:number;longestScreenOverStreak:number}
const base=(id:EntityId)=>`/api/v1/children/${id}`
export const activityApi={
 types:(id:EntityId)=>api<ActivityType[]>({url:`${base(id)}/activity-types`}),
 day:(id:EntityId,date='today')=>api<ActivityDay>({url:`${base(id)}/activity/${date}`}),
 activities:(id:EntityId,params:object)=>api<PageResponse<ActivitySession>>({url:`${base(id)}/activities`,params}),
 screens:(id:EntityId,params:object)=>api<PageResponse<ScreenSession>>({url:`${base(id)}/screen-sessions`,params}),
 saveActivity:(child:EntityId,data:object,id?:EntityId)=>api<ActivitySession>({url:id?`/api/v1/activities/${id}`:`${base(child)}/activities`,method:id?'PUT':'POST',data}),
 saveScreen:(child:EntityId,data:object,id?:EntityId)=>api<ScreenSession>({url:id?`/api/v1/screen-sessions/${id}`:`${base(child)}/screen-sessions`,method:id?'PUT':'POST',data}),
 removeActivity:(id:EntityId)=>api<void>({url:`/api/v1/activities/${id}`,method:'DELETE'}),
 removeScreen:(id:EntityId)=>api<void>({url:`/api/v1/screen-sessions/${id}`,method:'DELETE'}),
 trend:(id:EntityId,period='7d',to?:string)=>api<ActivityTrend>({url:`${base(id)}/activity/trend`,params:{period,to}}),
 targets:(id:EntityId)=>api<ActivityTarget[]>({url:`${base(id)}/activity-targets`}),
 saveTarget:(child:EntityId,data:object,id?:EntityId)=>api<ActivityTarget>({url:id?`/api/v1/activity-targets/${id}`:`${base(child)}/activity-targets`,method:id?'PUT':'POST',data}),
 removeTarget:(id:EntityId)=>api<void>({url:`/api/v1/activity-targets/${id}`,method:'DELETE'}),
 setting:(id:EntityId)=>api<ActivitySetting>({url:`${base(id)}/activity/settings`}),
 saveSetting:(id:EntityId,data:ActivitySetting)=>api<ActivitySetting>({url:`${base(id)}/activity/settings`,method:'PUT',data})
}
export const targetLabels:Record<TargetType,string>={TOTAL_ACTIVITY:'总活动',EXERCISE:'运动',MVPA:'中高强度活动',OUTDOOR:'户外',SCREEN_MAX:'屏幕上限'}
export const deviceLabels:Record<string,string>={PHONE:'手机',TABLET:'平板',TV:'电视',COMPUTER:'电脑',GAME_CONSOLE:'游戏机',SMART_DISPLAY:'智能屏',OTHER:'其他'}
export const usageLabels:Record<string,string>={VIDEO:'视频',GAME:'游戏',LEARNING:'学习',HOMEWORK:'作业',VIDEO_CALL:'视频通话',SOCIAL:'社交',OTHER:'其他'}
export const intensityLabels:Record<string,string>={VERY_LIGHT:'很轻',LIGHT:'轻度',MODERATE:'中等',VIGOROUS:'较高强度',VERY_VIGOROUS:'非常高',UNKNOWN:'不确定'}
export const activityMinutes=(minutes?:number|null)=>minutes==null?'未记录':`${Math.round(minutes)} 分钟`
