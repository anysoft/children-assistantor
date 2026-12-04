<script setup lang="ts">
import {computed,ref,watch} from 'vue'
import {api} from '@/api/http'
const props=defineProps<{childId:string}>(),data=ref<Record<string,any>>(),error=ref(false);let generation=0
const lowAge=computed(()=>data.value?.ageMonths<72),milestone=computed(()=>data.value?.milestoneOverview?.filter((m:any)=>m.hasObservation).sort((a:any,b:any)=>String(b.latestBySource?.[0]?.observedDate||'').localeCompare(String(a.latestBySource?.[0]?.observedDate||'')))[0])
watch(()=>props.childId,async id=>{const run=++generation;data.value=undefined;error.value=false;try{const result=await api<Record<string,any>>({url:`/api/v1/children/${id}/development/summary`});if(run===generation)data.value=result}catch{if(run===generation)error.value=true}},{immediate:true})
</script>
<template><section class="soft-card" style="margin-top:20px"><div class="title-row"><h3>发展与行为</h3><router-link :to="`/app/children/${childId}/development`">观察、学习与兴趣档案</router-link></div><p v-if="error">发展摘要暂不可用，可进入档案重试。</p><template v-else-if="data"><p>{{data.ageMonths}} 月龄 · {{data.childLocalDate}} · 当前记录持续中的兴趣 {{data.interests.length}} 项（最多显示 20 项）</p><p v-if="lowAge">最近能力观察：{{milestone?.nameCn||'尚未记录'}}；未观察不代表不会。</p><p v-else>学校适应：{{data.schoolAdaptation[0]?.overallNote||'尚未记录'}}；学习观察：{{data.learningOverview[0]?.description||'尚未记录'}}</p><p>最近观察：{{data.recentBehavior[0]?.description||'尚未记录'}}；近期情绪与学校表现请结合来源分别查看。</p><p>{{data.recentAssessment[0]?.assessmentName||'尚无专业评估记录'}}</p></template></section></template>
