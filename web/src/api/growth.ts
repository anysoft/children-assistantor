import type {Alert,PageResponse} from '@/types'
import {api} from './http'
export interface GrowthRecord {id:EntityId;childId:EntityId;measurementDate:string;heightCm:number;weightKg:number;bmi:number;headCircumferenceCm?:number;bodyFatPercent?:number;measurementSource:string;measurementNote?:string}
export interface GrowthAnalysis {heightPercentile?:number;weightPercentile?:number;bmiPercentile?:number;heightZScore?:number;weightZScore?:number;bmiZScore?:number;analysisStatus:string;standardVersion?:string;note?:string}
export interface GrowthPoint {record:GrowthRecord;age:{totalMonths:number;display?:string;years:number;months:number;days:number};analysis:GrowthAnalysis}
export interface GrowthSummary {latest?:GrowthRecord;age?:GrowthPoint['age'];analysis?:GrowthAnalysis;standardCode:string;trend:{period3m?:Change;period6m?:Change;period12m?:Change;heightVelocityCmPerYear?:number};activeAlertCount:number;latestAlert?:Alert}
export interface GrowthStandard {code:string;name:string;ageFromMonths:number;ageToMonths:number;versions:string[];source:string;available:boolean;note:string;artifactSha256?:string;sourceManifest?:string}
interface Change {heightDeltaCm:number;weightDeltaKg:number;intervalDays:number}
export interface CurvePoint {ageMonth:number;p3:number;p10:number;p25:number;p50:number;p75:number;p90:number;p97:number}
export const growthApi={
 list:(id:EntityId,page=1)=>api<PageResponse<GrowthRecord>>({url:`/api/v1/children/${id}/growth-records`,params:{page,size:20}}),
 summary:(id:EntityId,standardCode?:string)=>api<GrowthSummary>({url:`/api/v1/children/${id}/growth/summary`,params:{standardCode}}),
 trend:(id:EntityId,standardCode?:string)=>api<GrowthPoint[]>({url:`/api/v1/children/${id}/growth/trend`,params:{standardCode}}),
 create:(id:EntityId,data:object)=>api<GrowthRecord>({url:`/api/v1/children/${id}/growth-records`,method:'POST',data}),
 update:(id:EntityId,data:object)=>api<GrowthRecord>({url:`/api/v1/growth-records/${id}`,method:'PUT',data}),
 remove:(id:EntityId)=>api<void>({url:`/api/v1/growth-records/${id}`,method:'DELETE'}),
 curve:(code:string,gender:string,metric:string,ageFromMonths:number,ageToMonths:number)=>api<CurvePoint[]>({url:`/api/v1/growth-standards/${code}/curve`,params:{gender,metric,ageFromMonths,ageToMonths}}),
 standards:()=>api<GrowthStandard[]>({url:'/api/v1/growth-standards'})
}
