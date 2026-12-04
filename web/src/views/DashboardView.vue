<script setup lang="ts">
import { t as uiText } from '@/utils/language'
import PreventiveSummaryCards from '@/components/PreventiveSummaryCards.vue'
import DevelopmentSummaryCard from '@/components/DevelopmentSummaryCard.vue'
import {computed,onMounted,ref,watch} from 'vue'
import {courseApi,pickupApi,alertApi,memberApi,dailyApi} from '@/api'
import {sleepApi,sleepDuration,previousDay} from '@/api/sleep'
import type {SleepDay} from '@/api/sleep'
import {activityApi,activityMinutes} from '@/api/activity'
import type {ActivityDay,TargetType} from '@/api/activity'
import {growthApi} from '@/api/growth'
import type {GrowthSummary} from '@/api/growth'
import {useChildrenStore} from '@/stores/children'
import type {Alert,ChildMember,CourseSchedule,DailySummary,PickupRecord} from '@/types'
const store=useChildrenStore(),courses=ref<CourseSchedule[]>([]),pickups=ref<PickupRecord[]>([]),alerts=ref<Alert[]>([]),members=ref<ChildMember[]>([]),health=ref<DailySummary>(),growth=ref<GrowthSummary>(),loading=ref(false)
const healthVisible=computed(()=>!!store.current&&store.current.memberRole!=='PICKUP_ONLY'),membersVisible=computed(()=>['CHILD_OWNER','CHILD_ADMIN','GUARDIAN'].includes(store.current?.memberRole||''))
const sleep=ref<SleepDay>(),activity=ref<ActivityDay>()
const activityCards=[['exerciseMinutes','运动','EXERCISE'],['mvpaMinutes','MVPA','MVPA'],['outdoorMinutes','户外','OUTDOOR'],['screenMinutes','主动屏幕','SCREEN_MAX']] as const
function activityProgress(type:TargetType,actual?:number){
 const target=activity.value?.targets.find(t=>t.targetType===type)?.targetValueMinutes
 if(target==null)return '未设置家庭目标'
 if(actual==null)return `家庭${type==='SCREEN_MAX'?'上限':'目标'} ${target} 分钟 · 尚无记录`
 if(type==='SCREEN_MAX')return actual<=target?`上限 ${target} 分钟 · 剩余 ${target-actual} 分钟`:`上限 ${target} 分钟 · 超出 ${actual-target} 分钟`
 return `家庭目标 ${target} 分钟 · ${actual>=target?'已达标':`还差 ${target-actual} 分钟`}`
}
async function loadSleep(id:EntityId){const d=await sleepApi.day(id);return sleepApi.day(id,previousDay(d.childLocalDate))}
const last=computed(()=>courses.value.find(c=>c.lastClassOfDay))
const duration=(n?:number)=>n==null?'未记录':Math.floor(n/60)+'小时'+n%60+'分'
let generation=0
async function load(){const run=++generation,id=store.currentId;if(!id)return;loading.value=true;courses.value=[];pickups.value=[];alerts.value=[];members.value=[];health.value=undefined;growth.value=undefined;sleep.value=undefined;activity.value=undefined;try{const [c,p,a,m,h,g,s,act]=await Promise.all([courseApi.today(id),pickupApi.today(id),healthVisible.value?alertApi.list(id,'TRIGGERED'):Promise.resolve(null),membersVisible.value?memberApi.list(id):Promise.resolve([]),healthVisible.value?dailyApi.summary(id):Promise.resolve(undefined),healthVisible.value?growthApi.summary(id):Promise.resolve(undefined),healthVisible.value?loadSleep(id):Promise.resolve(undefined),healthVisible.value?activityApi.day(id):Promise.resolve(undefined)]);if(run!==generation)return;courses.value=c;pickups.value=p;alerts.value=a?.records||[];members.value=m;health.value=h;growth.value=g;sleep.value=s;activity.value=act}finally{if(run===generation)loading.value=false}}
onMounted(async()=>{await store.load();await load()});watch(()=>store.currentId,()=>void load())
</script>
<template><div v-loading="loading"><h1 class="page-title">{{store.current?.name||'我的家庭'}} · 今日概览</h1><p class="page-subtitle">今天的课程、接送与生活记录。</p><el-empty v-if="!store.current" description="请先添加或加入一位儿童"/><template v-else><PreventiveSummaryCards v-if="membersVisible&&store.currentId" :child-id="String(store.currentId)"/><div class="cards"><div class="soft-card"><span class="muted">今日课程</span><div class="metric">{{courses.length}} 节</div><p>{{courses[0]?.courseName||'今天没有课程'}}</p></div><div class="soft-card"><span class="muted">最后一节 · 放学</span><div class="metric">{{last?.endTime?.slice(0,5)||'—'}}</div><p>{{last?.courseName||'暂未设置'}}</p></div><div class="soft-card"><span class="muted">{{ uiText('今日接送', 'Today\'s pickups') }}</span><div class="metric">{{pickups.length}}</div><router-link :to="`/app/children/${store.currentId}/pickup`">查看接送</router-link></div><div v-if="healthVisible" class="soft-card"><span class="muted">待处理提醒</span><div class="metric">{{health?.alerts??alerts.length}}</div><p>{{alerts[0]?.title||'暂无待处理提醒'}}</p></div></div>
<section v-if="healthVisible" class="soft-card" style="margin-top:20px"><div class="title-row"><div><h3>今日健康 · {{health?.date}}</h3><p class="muted">记录 {{health?.recordedFieldCount??0}} / {{health?.totalFieldCount??8}} 项 · 任务 {{health?.completedTaskCount??0}} / {{health?.totalTaskCount??0}} 已完成</p></div><router-link :to="`/app/children/${store.currentId}/daily`"><el-button type="primary">{{store.current.memberRole==='VIEWER'?'查看记录':'继续记录'}}</el-button></router-link></div><div class="quick-grid"><div><b>牛奶</b><strong>{{health?.milkMl??'—'}} ml</strong></div><div><b>运动</b><strong>{{health?.exerciseMinutes??'—'}} min</strong></div><div><b>户外</b><strong>{{health?.outdoorMinutes??'—'}} min</strong></div></div></section>
<section v-if="healthVisible" class="soft-card" style="margin-top:20px"><div class="title-row"><h3>最近成长 · {{growth?.latest?.measurementDate||'尚未记录'}}</h3><router-link :to="`/app/children/${store.currentId}/growth`">查看生长曲线</router-link></div><div class="quick-grid"><div><b>身高</b><strong>{{growth?.latest?.heightCm??'—'}} cm</strong></div><div><b>体重</b><strong>{{growth?.latest?.weightKg??'—'}} kg</strong></div><div><b>BMI</b><strong>{{growth?.latest?.bmi??'—'}}</strong></div><div><b>测量时月龄</b><strong>{{growth?.age?.totalMonths??'—'}} 个月</strong></div></div><el-alert v-if="growth?.latestAlert" style="margin-top:14px" :title="growth.latestAlert.title" :description="`${growth.latestAlert.content}（待确认 ${growth.activeAlertCount} 条）`" :type="growth.latestAlert.alertLevel==='CRITICAL'?'error':growth.latestAlert.alertLevel==='WARNING'?'warning':'info'" :closable="false" show-icon/></section>
<section v-if="healthVisible" class="soft-card" style="margin-top:20px"><div class="title-row"><h3>专业睡眠 · {{sleep?.date}}</h3><router-link :to="`/app/children/${store.currentId}/sleep`">记录与趋势</router-link></div><div class="quick-grid"><div><b>昨夜睡眠</b><strong>{{sleepDuration(sleep?.summary?.nightSleepMinutes)}}</strong></div><div><b>午睡</b><strong>{{sleepDuration(sleep?.summary?.napMinutes)}}</strong></div><div><b>总睡眠（含午睡）</b><strong>{{sleepDuration(sleep?.summary?.totalSleepMinutes)}}</strong></div><div><b>入睡 / 醒来</b><strong>{{sleep?.summary?.sleepOnsetTime?.slice(0,5)||'—'}} / {{sleep?.summary?.wakeUpTime?.slice(0,5)||'—'}}</strong></div></div></section>
<section v-if="healthVisible" class="soft-card" style="margin-top:20px"><div class="title-row"><h3>专业活动与屏幕 · {{activity?.date}}</h3><router-link :to="`/app/children/${store.currentId}/activity`">活动记录与趋势</router-link></div><div class="quick-grid"><div v-for="[field,label,type] in activityCards" :key="field"><b>{{label}}</b><strong>{{activityMinutes(activity?.summary?.[field])}}</strong><small>{{activityProgress(type,activity?.summary?.[field])}}</small></div></div></section>
<DevelopmentSummaryCard v-if="membersVisible&&store.currentId" :child-id="String(store.currentId)"/><section v-if="membersVisible" class="soft-card" style="margin-top:20px"><h3>{{ uiText('家庭协作', 'Family collaboration') }}</h3><p class="muted">{{members.length}} 位家庭成员共同照顾 {{store.current.name}}</p><el-avatar v-for="m in members" :key="m.id" :src="m.avatarUrl" style="margin-right:8px">{{m.nickname?.slice(0,1)}}</el-avatar></section></template></div></template>
