import {api} from './http'
import type {PageResponse} from '@/types'
export interface SleepSession {id:EntityId;childId:EntityId;sleepType:string;sleepDate:string;timezone:string;sleepOnsetAt:string;wakeUpAt:string;bedTime?:string;sleepAttemptAt?:string;outOfBedAt?:string;calculatedSleepMinutes:number;awakeMinutes:number;awakeningCount:number;sleepEfficiencyPercent?:number;sleepLatencyMinutes?:number;sleepQuality:string;fallAsleepDifficulty:string;wakeMood:string;snoring:string;nightmare:string;remark?:string}
export interface Awakening {id:EntityId;awakenedAt?:string;backToSleepAt?:string;durationMinutes:number;reason?:string;remark?:string}
export interface SleepDetail {session:SleepSession;awakenings:Awakening[]}
export interface SleepDaily {summaryDate:string;nightSleepMinutes:number;napMinutes:number;totalSleepMinutes:number;sleepOnsetTime?:string;wakeUpTime?:string;bedTime?:string;awakeningCount:number;awakeMinutes:number;calculationStatus:string}
export interface SleepDay {childLocalDate:string;timezone:string;date:string;summary?:SleepDaily;sessions:SleepDetail[]}
export interface SleepTarget {id:EntityId;targetSleepMinutes?:number;targetBedTime?:string;targetSleepOnsetTime?:string;targetWakeTime?:string;validFrom:string;validTo?:string;remark?:string;reminderEnabled:boolean;remindBeforeMinutes:number}
export interface SleepReference {supported:boolean;reason?:string;standard?:{name:string;standardCode:string;standardVersion:string;source:string};range?:{minRecommendedMinutes:number;maxRecommendedMinutes:number}}
export interface Metric {average?:number;sampleDays:number}
export interface Timing {average?:string;standardDeviationMinutes?:number;sampleDays:number}
export interface SleepTrend {from:string;to:string;validDays:number;points:{date:string;summary?:SleepDaily;reference:SleepReference;target?:SleepTarget;valid:boolean}[];averageTotalSleepMinutes:Metric;averageNightSleepMinutes:Metric;averageNapMinutes:Metric;averageSleepLatency:Metric;averageAwakeningCount:Metric;averageSleepEfficiency:Metric;bedtime:Timing;sleepOnset:Timing;wakeTime:Timing;targetAchievedDays:number;targetSampleDays:number;lateDays:number;lowDays:number;socialJetlagMinutes?:number}
const base=(id:EntityId)=>`/api/v1/children/${id}`
export const sleepApi={
 day:(id:EntityId,date='today')=>api<SleepDay>({url:`${base(id)}/sleep/${date}`}),
 list:(id:EntityId,page=1)=>api<PageResponse<SleepSession>>({url:`${base(id)}/sleep-sessions`,params:{page,size:20}}),
 get:(id:EntityId)=>api<SleepDetail>({url:`/api/v1/sleep-sessions/${id}`}),
 create:(id:EntityId,data:object)=>api<SleepDetail>({url:`${base(id)}/sleep-sessions`,method:'POST',data}),
 update:(id:EntityId,data:object)=>api<SleepDetail>({url:`/api/v1/sleep-sessions/${id}`,method:'PUT',data}),
 remove:(id:EntityId)=>api<void>({url:`/api/v1/sleep-sessions/${id}`,method:'DELETE'}),
 addAwakening:(id:EntityId,data:object)=>api<SleepDetail>({url:`/api/v1/sleep-sessions/${id}/awakenings`,method:'POST',data}),
 updateAwakening:(id:EntityId,data:object)=>api<SleepDetail>({url:`/api/v1/sleep-awakenings/${id}`,method:'PUT',data}),
 removeAwakening:(id:EntityId)=>api<SleepDetail>({url:`/api/v1/sleep-awakenings/${id}`,method:'DELETE'}),
 trend:(id:EntityId,period='7d')=>api<SleepTrend>({url:`${base(id)}/sleep/trend`,params:{period}}),
 reference:(id:EntityId)=>api<SleepReference>({url:`${base(id)}/sleep/reference`}),
 targets:(id:EntityId)=>api<SleepTarget[]>({url:`${base(id)}/sleep-targets`}),
 saveTarget:(child:EntityId,data:object,id?:EntityId)=>api<SleepTarget>({url:id?`/api/v1/sleep-targets/${id}`:`${base(child)}/sleep-targets`,method:id?'PUT':'POST',data}),
 removeTarget:(id:EntityId)=>api<void>({url:`/api/v1/sleep-targets/${id}`,method:'DELETE'})
}
export function sleepDuration(minutes?:number){if(minutes==null)return '未记录';const m=Math.round(minutes);return `${Math.floor(m/60)}小时${m%60}分钟`}
export function previousDay(date:string){const d=new Date(date+'T12:00:00Z');d.setUTCDate(d.getUTCDate()-1);return d.toISOString().slice(0,10)}
