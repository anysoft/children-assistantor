<script setup lang="ts">
import { language, t } from "@/utils/language"

import {ref,onMounted,onBeforeUnmount,watch} from 'vue'
import * as echarts from 'echarts/core'
import {LineChart} from 'echarts/charts'
import {GridComponent,TooltipComponent,LegendComponent} from 'echarts/components'
import {CanvasRenderer} from 'echarts/renderers'
echarts.use([LineChart,GridComponent,TooltipComponent,LegendComponent,CanvasRenderer])
const props=defineProps<{section:Record<string,any>}>(),host=ref<HTMLDivElement>();let chart:echarts.ECharts|undefined,resize:ResizeObserver|undefined
function draw(){if(!chart)return;const data=props.section.content?.data||{},type=props.section.sectionType;let dates:string[]=[],series:object[]=[]
 if(type==='GROWTH'){dates=(data.records||[]).map((r:any)=>r.measurementDate);series=[{name:t('身高 cm', 'Height (cm)'),type:'line',connectNulls:false,data:(data.records||[]).map((r:any)=>r.heightCm??null)}]}
 else if(type==='SLEEP'){dates=(data.points||[]).map((p:any)=>p.date);series=[{name:t('睡眠分钟', 'Sleep (min)'),type:'line',connectNulls:false,data:(data.points||[]).map((p:any)=>p.valid?p.summary?.totalSleepMinutes??null:null)}]}
 else if(type==='ACTIVITY'||type==='SCREEN'){dates=(data.points||[]).map((p:any)=>p.date);series=(type==='SCREEN'?['screenMinutes']:['mvpaMinutes','outdoorMinutes']).map(k=>({name:k==='screenMinutes'?t('屏幕分钟', 'Screen time (min)'):k==='mvpaMinutes'?t('MVPA 分钟', 'MVPA (min)'):t('户外分钟', 'Outdoor time (min)'),type:'line',connectNulls:false,data:(data.points||[]).map((p:any)=>p.summary?.[k]??null)}))}
 else if(type==='NUTRITION'){dates=(data.days||[]).map((d:any)=>d.date);series=[{name:t('已记录能量 kcal', 'Recorded energy (kcal)'),type:'line',connectNulls:false,data:(data.days||[]).map((d:any)=>d.nutrients?.find((n:any)=>n.code==='ENERGY_KCAL')?.actual??null)}]}
 chart.setOption({tooltip:{trigger:'axis'},legend:{bottom:0},grid:{left:55,right:20,top:20,bottom:65},xAxis:{type:'category',data:dates},yAxis:{type:'value'},series},true)}
onMounted(()=>{if(host.value){chart=echarts.init(host.value);draw();resize=new ResizeObserver(()=>chart?.resize());resize.observe(host.value)}});watch(()=>[props.section,language.value],draw,{deep:true});onBeforeUnmount(()=>{resize?.disconnect();chart?.dispose()})
</script>
<template><div ref="host" class="chart" role="img" :aria-label="section.title+t('记录趋势，缺失值不连线', ' trend, with gaps for missing values')"/></template>
<style scoped>.chart{width:100%;height:280px}</style>
