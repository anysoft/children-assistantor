<script setup lang="ts">
import {computed,onBeforeUnmount,onMounted,ref,watch} from 'vue'
import * as echarts from 'echarts/core'
import {LineChart,ScatterChart} from 'echarts/charts'
import {GridComponent,TooltipComponent,LegendComponent,DataZoomComponent} from 'echarts/components'
import {CanvasRenderer} from 'echarts/renderers'
import {growthApi} from '@/api/growth'
import type {GrowthPoint,CurvePoint} from '@/api/growth'
echarts.use([LineChart,ScatterChart,GridComponent,TooltipComponent,LegendComponent,DataZoomComponent,CanvasRenderer])
const props=defineProps<{points:GrowthPoint[];gender:string;standard:string;metric:'HEIGHT'|'WEIGHT'|'BMI'}>()
const host=ref<HTMLDivElement>(),error=ref(''),loading=ref(false)
let chart:echarts.ECharts|undefined,observer:ResizeObserver|undefined,generation=0
const labels={HEIGHT:'身高（cm）',WEIGHT:'体重（kg）',BMI:'BMI（kg/m²）'}
const field=computed(()=>'HEIGHT'===props.metric?'heightCm':'WEIGHT'===props.metric?'weightKg':'bmi')
async function draw(){
 if(!chart)return
 const run=++generation;loading.value=true;error.value=''
 const ages=props.points.map(p=>p.age.totalMonths)
 const from=Math.max(0,Math.min(...ages,0)),to=Math.min(228,Math.max(24,...ages.map(a=>a+12)))
 let curve:CurvePoint[]=[]
 try{if(props.standard==='WHO'&&['MALE','FEMALE'].includes(props.gender))curve=await growthApi.curve(props.standard,props.gender,({HEIGHT:'HEIGHT_FOR_AGE',WEIGHT:'WEIGHT_FOR_AGE',BMI:'BMI_FOR_AGE'}[props.metric]),from,to)}
 catch{error.value='参考曲线暂不可用，仍显示实际测量。'}
 if(run!==generation)return
 const names=['p3','p10','p25','p50','p75','p90','p97'] as const
 chart.setOption({
  animation:false,aria:{enabled:true},tooltip:{trigger:'axis',renderMode:'richText'},legend:{bottom:0,type:'scroll'},
  grid:{left:65,right:20,top:45,bottom:100},
  xAxis:{type:'value',name:'月龄',min:from},yAxis:{type:'value',name:labels[props.metric],scale:true},
  dataZoom:[{type:'inside'},{type:'slider',bottom:38}],
  series:[...names.map(key=>({name:key.toUpperCase(),type:'line',showSymbol:false,connectNulls:false,lineStyle:{width:key==='p50'?2:1,type:'dashed'},data:curve.map(p=>[p.ageMonth,p[key]])})),
   {name:'实际测量',type:'line',symbolSize:9,lineStyle:{width:3},itemStyle:{color:'#237b65'},data:props.points.map(p=>[p.age.totalMonths,p.record[field.value]])}]
 },true);loading.value=false
}
onMounted(()=>{chart=echarts.init(host.value!);observer=new ResizeObserver(()=>chart?.resize());observer.observe(host.value!);void draw()})
watch(()=>[props.points,props.metric,props.gender,props.standard],()=>void draw(),{deep:true})
onBeforeUnmount(()=>{generation++;observer?.disconnect();chart?.dispose()})
</script>
<template><div><p v-if="error" role="status" class="muted">{{error}}</p><div ref="host" v-loading="loading" class="growth-chart" role="img" :aria-label="labels[metric]+'成长曲线'"/></div></template>
<style scoped>.growth-chart{height:420px;width:100%;min-width:0}@media(max-width:600px){.growth-chart{height:340px}}</style>
