<script setup lang="ts">
import { t as uiText } from '@/utils/language'
import {ref} from 'vue'
import {ElMessage} from 'element-plus'
import {api} from '@/api/http'
import type {GrowthRecord,GrowthAnalysis} from '@/api/growth'
import type {PageResponse} from '@/types'
const childId=ref(''),range=ref<string[]>([]),rows=ref<GrowthRecord[]>([]),total=ref(0),page=ref(1),loading=ref(false),detail=ref<GrowthAnalysis>(),dialog=ref(false)
async function load(){if(!childId.value){ElMessage.warning('请先指定儿童 ID');return}loading.value=true;rows.value=[];try{const result=await api<PageResponse<GrowthRecord>>({url:'/api/v1/admin/growth-records',params:{childId:childId.value,from:range.value?.[0],to:range.value?.[1],page:page.value,size:20}});rows.value=result.records;total.value=result.total}finally{loading.value=false}}
async function analysis(row:GrowthRecord){detail.value=await api<GrowthAnalysis>({url:`/api/v1/admin/growth-records/${row.id}/analysis`});dialog.value=true}
</script>
<template><div><h1 class="page-title">{{ uiText('生长记录查询', 'Growth records') }}</h1><p class="page-subtitle">查询指定儿童的测量与分析；读取行为写入审计，不在管理首页展示健康明细。</p><div class="soft-card"><div class="filters"><el-input v-model="childId" inputmode="numeric" placeholder="儿童 ID（必填）" style="width:230px"/><el-date-picker v-model="range" type="daterange" value-format="YYYY-MM-DD"/><el-button type="primary" @click="page=1;load()">{{ uiText('查询', 'Search') }}</el-button></div><el-table v-loading="loading" :data="rows"><el-table-column prop="measurementDate" label="测量日期"/><el-table-column prop="heightCm" label="身高 cm"/><el-table-column prop="weightKg" label="体重 kg"/><el-table-column prop="bmi" label="BMI"/><el-table-column label="分析"><template #default="{row}"><el-button link type="primary" @click="analysis(row)">查看分析</el-button></template></el-table-column></el-table><el-pagination v-model:current-page="page" :total="total" :page-size="20" layout="prev,pager,next,total" @current-change="load"/></div>
<el-dialog v-model="dialog" title="测量分析" width="min(520px,94vw)"><el-descriptions :column="1" border><el-descriptions-item label="标准版本">{{detail?.standardVersion}}</el-descriptions-item><el-descriptions-item label="身高 Z 分数">{{detail?.heightZScore??'不可用'}}</el-descriptions-item><el-descriptions-item label="体重 Z 分数">{{detail?.weightZScore??'不可用'}}</el-descriptions-item><el-descriptions-item label="BMI Z 分数">{{detail?.bmiZScore??'不可用'}}</el-descriptions-item><el-descriptions-item label="说明">{{detail?.note}}</el-descriptions-item></el-descriptions></el-dialog></div></template>
<style scoped>.filters{display:flex;gap:12px;flex-wrap:wrap;margin-bottom:20px}</style>
