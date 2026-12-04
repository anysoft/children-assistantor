<script setup lang="ts">
import {ref,watch,onMounted,onBeforeUnmount} from 'vue'
import * as echarts from 'echarts/core'
import {BarChart} from 'echarts/charts'
import {GridComponent,TooltipComponent,LegendComponent} from 'echarts/components'
import {CanvasRenderer} from 'echarts/renderers'
echarts.use([BarChart,GridComponent,TooltipComponent,LegendComponent,CanvasRenderer])
const props=defineProps<{daily:Record<string,any>[]}>(),host=ref<HTMLDivElement>()
let chart:echarts.ECharts|undefined,observer:ResizeObserver|undefined
function draw(){chart?.setOption({animation:false,tooltip:{trigger:'axis',renderMode:'richText'},legend:{bottom:0},grid:{left:45,right:15,top:35,bottom:60},xAxis:{type:'category',data:props.daily.map(d=>d.date)},yAxis:{type:'value',name:'记录条数',minInterval:1},series:[['行为','behaviorCount'],['情绪','emotionCount'],['学习','learningCount']].map(([name,key])=>({name,type:'bar',data:props.daily.map(d=>d[key!]??null)}))},true)}
onMounted(()=>{chart=echarts.init(host.value!);observer=new ResizeObserver(()=>chart?.resize());observer.observe(host.value!);draw()});watch(()=>props.daily,draw,{deep:true});onBeforeUnmount(()=>{observer?.disconnect();chart?.dispose()})
</script>
<template><div ref="host" class="chart" role="img" aria-label="每日观察记录条数；空白代表未记录，非心理或能力评分"/></template>
<style scoped>.chart{width:100%;height:280px;min-width:0}</style>
