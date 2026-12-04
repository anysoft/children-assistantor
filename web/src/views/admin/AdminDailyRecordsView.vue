<script setup lang="ts">
import { t as uiText } from '@/utils/language'
import {ref} from 'vue'
import {ElMessage} from 'element-plus'
import {adminDailyApi} from '@/api'
import type {DailyRecord} from '@/types'
const childId=ref(''),range=ref<string[]>([]),rows=ref<DailyRecord[]>([]),total=ref(0),page=ref(1),loading=ref(false)
async function load(){if(!childId.value){ElMessage.warning('请先指定儿童 ID');return}loading.value=true;rows.value=[];try{const result=await adminDailyApi.list(childId.value,range.value?.[0],range.value?.[1],page.value);rows.value=result.records;total.value=result.total}finally{loading.value=false}}
</script>
<template><div><h1 class="page-title">{{ uiText('每日记录查询', 'Daily records') }}</h1><p class="page-subtitle">仅在有明确排查需要时查询指定儿童。每次读取都会记入审计日志。</p><div class="soft-card"><div class="filters"><el-input v-model="childId" inputmode="numeric" placeholder="儿童 ID（必填）" style="width:230px"/><el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期"/><el-button type="primary" @click="page=1;load()">{{ uiText('查询', 'Search') }}</el-button></div><el-table v-loading="loading" :data="rows" stripe><el-table-column prop="recordDate" :label="uiText('日期', 'Date')" width="120"/><el-table-column prop="milkMl" label="牛奶 ml"/><el-table-column prop="sleepMinutes" label="睡眠 min"/><el-table-column prop="exerciseMinutes" label="运动 min"/><el-table-column prop="outdoorMinutes" label="户外 min"/><el-table-column prop="createdBy" label="创建人"/><el-table-column prop="updatedBy" label="更新人"/><el-table-column prop="updatedAt" label="更新时间" min-width="170"/></el-table><el-pagination v-model:current-page="page" :total="total" :page-size="20" layout="prev,pager,next,total" @current-change="load"/></div></div></template>
<style scoped>.filters{display:flex;gap:12px;flex-wrap:wrap;margin-bottom:20px}</style>
