<script setup lang="ts">
import {ref,onMounted,onBeforeUnmount,watch} from 'vue'
import * as echarts from 'echarts/core'
import {LineChart} from 'echarts/charts'
import {GridComponent,TooltipComponent,LegendComponent} from 'echarts/components'
import {CanvasRenderer} from 'echarts/renderers'
echarts.use([LineChart,GridComponent,TooltipComponent,LegendComponent,CanvasRenderer])
const props=defineProps<{rows:Record<string,any>[];kind:'acuity'|'se'|'axial'}>()
const host=ref<HTMLDivElement>();let chart:echarts.ECharts|undefined,observer:ResizeObserver|undefined
function draw(){if(!chart)return
 const grouped=new Map<string,[string,number|null][]>()
 function add(name:string,date:string,value:unknown){const entries=grouped.get(name)||[];entries.push([date,value==null?null:Number(value)]);grouped.set(name,entries)}
 for(const r of props.rows){
  if(props.kind==='acuity')for(const [key,label] of [['uncorrectedVisualAcuityRight','右裸眼'],['uncorrectedVisualAcuityLeft','左裸眼'],['correctedVisualAcuityRight','右矫正'],['correctedVisualAcuityLeft','左矫正']])add(`${label} · ${r.acuityScale}`,r.examDate,r[key!])
  if(props.kind==='axial'){add(`右眼 · ${r.deviceName||'设备未记录'}`,r.measuredAt,r.rightEyeMm);add(`左眼 · ${r.deviceName||'设备未记录'}`,r.measuredAt,r.leftEyeMm)}
  if(props.kind==='se')for(const value of r.refractions||[])add(`${value.eye==='RIGHT'?'右眼':'左眼'} · ${value.measurementMethod} · 散瞳 ${value.cycloplegic}`,r.examDate,value.sphericalEquivalent)
 }
 // A visit without this measurement is missing, not a line across an unknown result.
 const dates=[...new Set(props.rows.map(r=>r.examDate||r.measuredAt))]
 for(const data of grouped.values())for(const date of dates)if(!data.some(point=>point[0]===date))data.push([date,null])
 chart.setOption({animation:false,tooltip:{trigger:'axis',renderMode:'richText'},legend:{type:'scroll',bottom:0},grid:{left:55,right:20,top:35,bottom:70},xAxis:{type:'time'},yAxis:{type:'value',scale:true,name:props.kind==='axial'?'mm':props.kind==='se'?'D':'原标度'},series:[...grouped].map(([name,data])=>({name,type:'line',connectNulls:false,showSymbol:true,data:data.sort((a,b)=>a[0].localeCompare(b[0]))}))},true)
}
onMounted(()=>{chart=echarts.init(host.value!);observer=new ResizeObserver(()=>chart?.resize());observer.observe(host.value!);draw()})
watch(()=>[props.rows,props.kind],draw,{deep:true});onBeforeUnmount(()=>{observer?.disconnect();chart?.dispose()})
</script>
<template><div ref="host" class="chart" role="img" :aria-label="kind==='se'?'按测量方法分组的验光 SE 趋势':kind==='axial'?'按设备分组的眼轴趋势':'按原始标度分组的视力趋势'"/></template>
<style scoped>.chart{width:100%;height:320px;min-width:0}</style>
