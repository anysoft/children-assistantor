<script setup lang="ts">
import { t as uiText } from '@/utils/language'
import {computed,ref,watch} from 'vue'
import {useRoute} from 'vue-router'
import {dailyApi} from '@/api'
import type {TimelineEvent} from '@/types'
const route=useRoute(),childId=computed(()=>String(route.params.childId))
const events=ref<TimelineEvent[]>([]),filter=ref(''),range=ref<string[]>([]),page=ref(1),total=ref(0),loading=ref(false)
const labels:Record<string,string>={GROWTH:'🌱 成长',DAILY_CHECKIN:'☀ 日常生活',PICKUP:'🏠 接送',COURSE:'📚 课程',ALERT:'🔔 提醒'}
const groups=computed(()=>events.value.reduce<Record<string,TimelineEvent[]>>((all,event)=>{(all[event.eventDate]??=[]).push(event);return all},{}))
let generation=0
async function load(){const run=++generation;loading.value=true;try{const result=await dailyApi.timeline(childId.value,filter.value||undefined,page.value,range.value?.[0],range.value?.[1]);if(run===generation){events.value=result.records;total.value=result.total}}finally{if(run===generation)loading.value=false}}
watch([childId,filter,range],()=>{page.value=1;events.value=[];void load()},{immediate:true})
</script>
<template>
 <div><h1 class="page-title">{{ uiText('成长时间轴', 'Growth timeline') }}</h1><p class="page-subtitle">留住成长与生活中的重要时刻。</p>
 <div class="timeline-filters"><el-radio-group v-model="filter"><el-radio-button value="">全部</el-radio-button><el-radio-button value="GROWTH">成长</el-radio-button><el-radio-button value="DAILY_CHECKIN">生活</el-radio-button><el-radio-button value="PICKUP">接送</el-radio-button><el-radio-button value="ALERT">告警</el-radio-button></el-radio-group>
 <el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期"/></div>
 <div v-loading="loading"><section v-for="(items,date) in groups" :key="date" class="timeline-day"><h3>{{date}}</h3><el-timeline><el-timeline-item v-for="item in items" :key="item.id" :timestamp="item.eventTime?.slice(0,5)||item.eventAt?.slice(11,16)" placement="top"><div class="soft-card"><span class="muted">{{labels[item.eventType]||'生活记事'}}</span><h3>{{item.title}}</h3><p class="muted">{{item.summary}}</p></div></el-timeline-item></el-timeline></section>
 <el-empty v-if="!loading&&!events.length" description="这个时间段还没有记录"/></div>
 <el-pagination v-model:current-page="page" :total="total" :page-size="20" layout="prev,pager,next,total" @current-change="load"/>
 </div>
</template>
<style scoped>.timeline-filters{display:flex;gap:16px;flex-wrap:wrap;margin-bottom:24px}</style>
