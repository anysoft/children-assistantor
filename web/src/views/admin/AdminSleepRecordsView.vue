<script setup lang="ts">
import { t as uiText } from '@/utils/language'
import {ref} from 'vue'
import {ElMessage} from 'element-plus'
import {api} from '@/api/http'
import {sleepDuration} from '@/api/sleep'
import type {SleepSession} from '@/api/sleep'
import type {PageResponse} from '@/types'
const childId=ref(''),range=ref<string[]>([]),rows=ref<SleepSession[]>([]),total=ref(0),page=ref(1),loading=ref(false)
async function load(){if(!/^\d+$/.test(childId.value)){ElMessage.warning('请指定有效儿童 ID');return}loading.value=true;rows.value=[];try{const r=await api<PageResponse<SleepSession>>({url:'/api/v1/admin/sleep-records',params:{childId:childId.value,from:range.value?.[0],to:range.value?.[1],page:page.value,size:20}});rows.value=r.records;total.value=r.total}finally{loading.value=false}}
</script>
<template><div><h1 class="page-title">{{ uiText('睡眠记录查询', 'Sleep records') }}</h1><p>仅用于明确授权的排查，需 CHILD_READ 权限，每次读取记录审计。</p><section class="soft-card"><div class="filters"><el-input v-model="childId" placeholder="儿童 ID（必填）" style="width:230px"/><el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期"/><el-button type="primary" @click="page=1;load()">{{ uiText('查询', 'Search') }}</el-button></div><el-table :data="rows" v-loading="loading"><el-table-column prop="sleepDate" label="归属日期" min-width="115"/><el-table-column prop="timezone" label="事件时区" min-width="140"/><el-table-column prop="sleepOnsetAt" label="入睡" min-width="180"/><el-table-column prop="wakeUpAt" label="醒来" min-width="180"/><el-table-column label="实际睡眠" min-width="130"><template #default="{row}">{{sleepDuration(row.calculatedSleepMinutes)}}</template></el-table-column><el-table-column prop="awakeMinutes" label="夜醒分钟"/><el-table-column prop="updatedBy" label="更新人"/></el-table><el-pagination v-model:current-page="page" :total="total" :page-size="20" layout="prev,pager,next,total" @current-change="load"/></section></div></template>
<style scoped>.filters{display:flex;gap:12px;flex-wrap:wrap;margin-bottom:20px}.filters>*{flex-shrink:0}@media(max-width:700px){.filters{display:grid;grid-template-columns:minmax(0,1fr)}.filters :deep(.el-date-editor),.filters :deep(.el-input){width:100%!important;min-width:0;box-sizing:border-box}.filters>.el-button{justify-self:start;margin:0}}</style>
