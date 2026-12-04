<script setup lang="ts">
import {ref,onMounted,onBeforeUnmount,watch} from 'vue'
import * as echarts from 'echarts/core'
import {LineChart} from 'echarts/charts'
import {GridComponent,TooltipComponent,LegendComponent,MarkAreaComponent} from 'echarts/components'
import {CanvasRenderer} from 'echarts/renderers'
import type {SleepTrend} from '@/api/sleep'
echarts.use([LineChart,GridComponent,TooltipComponent,LegendComponent,MarkAreaComponent,CanvasRenderer])
const props=defineProps<{trend:SleepTrend;kind:'duration'|'bedtime'|'wake'}>(),host=ref<HTMLDivElement>()
let chart:echarts.ECharts|undefined,observer:ResizeObserver|undefined
function clock(value?:string){if(!value)return null;const [h,m]=value.split(':').map(Number);const n=h!+m!/60;return props.kind==='bedtime'&&n<12?n+24:n}
function clockLabel(v:number){return String(Math.floor(v)%24).padStart(2,'0')+':'+String(Math.round((v%1)*60)).padStart(2,'0')}
function draw(){
 if(!chart)return
 const duration=props.kind==='duration',points=props.trend.points
 const series:object[]=duration?[
  {name:'实际总睡眠',type:'line',connectNulls:false,data:points.map(p=>p.valid?p.summary!.totalSleepMinutes/60:null)},
  {name:'参考下限',type:'line',showSymbol:false,lineStyle:{type:'dashed'},data:points.map(p=>p.reference.range?p.reference.range.minRecommendedMinutes/60:null)},
  {name:'参考上限',type:'line',showSymbol:false,lineStyle:{type:'dashed'},data:points.map(p=>p.reference.range?p.reference.range.maxRecommendedMinutes/60:null)},
  {name:'家庭目标',type:'line',showSymbol:false,lineStyle:{type:'dotted'},data:points.map(p=>p.target?.targetSleepMinutes?p.target.targetSleepMinutes/60:null)}
 ]:[{name:props.kind==='bedtime'?'实际入睡':'最终醒来',type:'line',connectNulls:false,data:points.map(p=>clock(props.kind==='bedtime'?p.summary?.sleepOnsetTime:p.summary?.wakeUpTime))}]
 chart.setOption({animation:false,tooltip:{trigger:'axis',renderMode:'richText'},legend:{bottom:0},grid:{left:55,right:15,top:35,bottom:70},xAxis:{type:'category',data:points.map(p=>p.date.slice(5))},yAxis:{type:'value',name:duration?'小时':'当地时间',scale:true,axisLabel:duration?{}:{formatter:clockLabel}},series},true)
}
onMounted(()=>{chart=echarts.init(host.value!);observer=new ResizeObserver(()=>chart?.resize());observer.observe(host.value!);draw()})
watch(()=>[props.trend,props.kind],draw,{deep:true})
onBeforeUnmount(()=>{observer?.disconnect();chart?.dispose()})
</script>
<template><div ref="host" class="sleep-chart" role="img" :aria-label="kind==='duration'?'睡眠时长趋势':kind==='bedtime'?'入睡时间趋势':'醒来时间趋势'"/></template>
<style scoped>.sleep-chart{height:300px;width:100%;min-width:0}</style>
