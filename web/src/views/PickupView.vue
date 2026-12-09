<script setup lang="ts">
import { optionLabel, enumLabel } from "@/utils/labels"


import { language, t as uiText } from '@/utils/language'
import{computed,ref,watch}from'vue';import{useRoute}from'vue-router';import{ElMessage}from'element-plus';import{pickupApi}from'@/api';import{useChildrenStore}from'@/stores/children';import type{PickupPlan,PickupRecord}from'@/types';
const route=useRoute(),children=useChildrenStore(),days=ref<{date:string;plans:PickupPlan[]}[]>([]),records=ref<PickupRecord[]>([]),loading=ref(false),childId=computed(()=>String(route.params.childId));const role=computed(()=>children.children.find(item=>item.childId===childId.value)?.memberRole);const canConfirm=computed(()=>['CHILD_OWNER','CHILD_ADMIN','GUARDIAN','PICKUP_ONLY'].includes(role.value||''));
async function load(){const id=childId.value
 if(!id)return
 const [upcoming,today]=await Promise.all([pickupApi.upcoming(id),pickupApi.today(id)])
 if(id===childId.value){days.value=upcoming;records.value=today}}
const locations=computed(()=>new Map(days.value.flatMap(day=>day.plans.map(plan=>[String(plan.id),plan.pickupLocation] as const))))
function dateLabel(date:string){
 return new Intl.DateTimeFormat(language.value==='zh'?'zh-CN':'en-US',{year:'numeric',month:'short',day:'numeric',weekday:'long',timeZone:'UTC'}).format(new Date(date+'T00:00:00Z'))
}
function timeLabel(value:string){return (value.split('T')[1] ?? value).slice(0,5)}
async function update(record:PickupRecord,status:string){loading.value=true;try{await pickupApi.status(record.id,status);ElMessage.success('接送状态已更新');await load()}finally{loading.value=false}}
watch(childId,load,{immediate:true})
</script>
<template><div><h1 class="page-title">{{ uiText('今日接送', 'Today\'s pickups') }}</h1><p class="page-subtitle">从出发到接到，全家实时掌握进度。</p><div class="pickup-layout"><div class="soft-card"><h3>{{ uiText('接送进度', 'Pickup progress') }}</h3><el-timeline v-if="records.length"><el-timeline-item v-for="record in records" :key="record.id" :timestamp="`${dateLabel(record.scheduleDate)} ${timeLabel(record.expectedPickupTime)}`" :type="record.pickupStatus==='PICKED_UP'?'success':record.pickupStatus==='LATE'?'danger':'primary'"><div class="timeline-card"><b>{{record.pickupStatus === 'PENDING' ? optionLabel('PENDING', '待出发') : enumLabel(record.pickupStatus)}}</b><span>{{uiText('接送地点','Pickup location')}} · {{locations.get(String(record.pickupPlanId)) || uiText('未填写','Not specified')}}</span><span class="muted">预计接送时间 {{timeLabel(record.expectedPickupTime)}}</span><div v-if="canConfirm&&!['PICKED_UP','ARRIVED_HOME','CANCELLED'].includes(record.pickupStatus)" class="quick-actions"><el-button size="small" :loading="loading" @click="update(record,'DEPARTED')">已出发</el-button><el-button size="small" :loading="loading" @click="update(record,'ARRIVED')">已到达</el-button><el-button size="small" type="success" :loading="loading" @click="update(record,'PICKED_UP')">确认接到</el-button></div><div v-if="canConfirm&&record.pickupStatus==='PICKED_UP'" class="quick-actions"><el-button size="small" type="success" :loading="loading" @click="update(record,'ARRIVED_HOME')">确认到家</el-button></div></div></el-timeline-item></el-timeline><el-empty v-else description="今天没有接送任务"/></div><div class="soft-card"><h3>{{ uiText('未来七天接送计划（含今天）', 'Pickup plans for the next seven days, including today') }}</h3><section v-for="day in days" :key="day.date"><h4>{{ dateLabel(day.date) }}</h4><div v-for="plan in day.plans" :key="plan.id" class="plan-row"><div><b>{{plan.pickupLocation}}</b><p class="muted">{{plan.expectedPickupTime.slice(0,5)}} · {{ uiText(`提前 ${plan.remindBeforeMinutes} 分钟提醒`, `Remind ${plan.remindBeforeMinutes} min before pickup`) }}</p></div></div></section><el-empty v-if="!days.length" :description="uiText('未来七天没有接送安排', 'No pickups scheduled in the next seven days')"/></div></div></div></template>
