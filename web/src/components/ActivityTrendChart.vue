<script setup lang="ts">
import {ref,onMounted,onBeforeUnmount,watch} from 'vue'
import * as echarts from 'echarts/core'
import {LineChart} from 'echarts/charts'
import {GridComponent,TooltipComponent,LegendComponent} from 'echarts/components'
import {CanvasRenderer} from 'echarts/renderers'
import type {ActivityTrend,TargetType} from '@/api/activity'
echarts.use([LineChart,GridComponent,TooltipComponent,LegendComponent,CanvasRenderer])
const props=defineProps<{trend:ActivityTrend}>(),host=ref<HTMLDivElement>()
let chart:echarts.ECharts|undefined,observer:ResizeObserver|undefined
function draw(){
 if(!chart)return
 const points=props.trend.points,definitions=[['totalActivityMinutes','总活动','TOTAL_ACTIVITY'],['exerciseMinutes','运动','EXERCISE'],['mvpaMinutes','MVPA','MVPA'],['outdoorMinutes','户外','OUTDOOR'],['screenMinutes','屏幕','SCREEN_MAX']] as const
 const series:object[]=[]
 for(const [field,label,target] of definitions){series.push({name:label,type:'line',connectNulls:false,data:points.map(p=>p.summary?.[field]??null)});series.push({name:label+'家庭目标',type:'line',connectNulls:false,showSymbol:false,lineStyle:{type:'dashed'},data:points.map(p=>p.targets[target as TargetType]?.targetValueMinutes??null)})}
 chart.setOption({animation:false,tooltip:{trigger:'axis',renderMode:'richText'},legend:{type:'scroll',bottom:0},grid:{left:48,right:15,top:30,bottom:55},xAxis:{type:'category',data:points.map(p=>p.date.slice(5))},yAxis:{type:'value',name:'分钟',min:0},series},true)
}
onMounted(()=>{chart=echarts.init(host.value!);observer=new ResizeObserver(()=>chart?.resize());observer.observe(host.value!);draw()})
watch(()=>props.trend,draw,{deep:true});onBeforeUnmount(()=>{observer?.disconnect();chart?.dispose()})
</script>
<template><div ref="host" class="activity-chart" role="img" aria-label="总活动、运动、MVPA、户外与屏幕时间趋势"/></template>
<style scoped>.activity-chart{width:100%;min-width:0;height:340px}</style>
