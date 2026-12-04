<script setup lang="ts">
import { labelOrText, enumLabel } from "@/utils/labels"


import { t as uiText } from '@/utils/language'
import {computed,onMounted,ref,watch} from 'vue'
import {useRoute,onBeforeRouteLeave,onBeforeRouteUpdate} from 'vue-router'
import {dailyApi} from '@/api'
import {api} from '@/api/http'
import {useChildrenStore} from '@/stores/children'
import type {DailyRecord,DailyTask,WeeklySummary} from '@/types'
const route=useRoute(),children=useChildrenStore()
const childId=computed(()=>String(route.params.childId))
const canWrite=computed(()=>['CHILD_OWNER','CHILD_ADMIN','GUARDIAN'].includes(children.children.find(c=>c.childId===childId.value)?.memberRole||''))
const date=ref(''),today=ref(''),record=ref<DailyRecord|null>(null),tasks=ref<DailyTask[]>([]),week=ref<WeeklySummary|null>(null)
const saveState=ref('已保存'),error=ref(''),busy=ref(true)
let loadVersion=0
let pending:Partial<DailyRecord>={},timer:ReturnType<typeof setTimeout>|undefined,inflight:Promise<boolean>|null=null
const meals={NOT_RECORDED:'未记录',SKIPPED:'未吃',SMALL:'少量',NORMAL:'正常',LARGE:'较多'}
const levels={NOT_RECORDED:'未记录',POOR:'较差',LOW:'偏低',NORMAL:'正常',GOOD:'良好',EXCELLENT:'很好'}
const stools={NOT_RECORDED:'未记录',NORMAL:'正常',CONSTIPATION:'便秘',LOOSE:'偏稀',DIARRHEA:'腹泻',ABNORMAL:'异常',OTHER:'其他'}
const mealFields=[{field:'breakfastStatus',name:'早餐'},{field:'lunchStatus',name:'午餐'},{field:'dinnerStatus',name:'晚餐'}] as const
const numeric=[
 {field:'milkMl',name:'牛奶',unit:'ml',max:5000,steps:[-100,-50,50,100]},
 {field:'waterMl',name:'饮水',unit:'ml',max:10000,steps:[100,200]},
 {field:'eggCount',name:'鸡蛋',unit:'个',max:20,steps:[-1,1]},
 {field:'exerciseMinutes',name:'运动',unit:'分钟',max:1440,steps:[15,30]},
 {field:'outdoorMinutes',name:'户外',unit:'分钟',max:1440,steps:[30,60]},
 {field:'screenMinutes',name:'屏幕',unit:'分钟',max:1440,steps:[15]},
 {field:'sleepMinutes',name:'夜间睡眠',unit:'分钟',max:1440,steps:[]},
 {field:'napMinutes',name:'午睡',unit:'分钟',max:720,steps:[]}
] as const
const durations=(v?:number|null)=>v==null?'未记录':`${Math.floor(Math.round(v)/60)}小时${Math.round(v)%60}分`
function healthOwned(field:string){const source:Record<string,keyof DailyRecord>={hasSymptom:'symptomSourceType',hasFever:'feverSourceType',temperatureCelsius:'temperatureSourceType',stoolStatus:'stoolSourceType',stoolCount:'stoolSourceType',appetiteLevel:'appetiteSourceType',energyLevel:'energySourceType',moodLevel:'moodSourceType'};return source[field]!=null&&record.value?.[source[field]]==='HEALTH'}
function activityOwned(field:string){return record.value?.[({exerciseMinutes:'exerciseSourceType',outdoorMinutes:'outdoorSourceType',screenMinutes:'screenSourceType'} as const)[field as 'exerciseMinutes'|'outdoorMinutes'|'screenMinutes']]==='ACTIVITY'}
function taskProgress(task:DailyTask){
 if(task.completedValue==null)return '尚未记录'
 if(task.comparisonType==='MAX_TARGET'){const remaining=(task.targetValue??0)-task.completedValue;return remaining>=0?`已用 ${task.completedValue}，剩余 ${remaining} ${task.targetUnit??''}`:`已用 ${task.completedValue}，超出 ${-remaining} ${task.targetUnit??''}`}
 if(task.comparisonType==='BOOLEAN_TARGET')return task.completedValue>0?'已达成':'未达成'
 return `${task.completedValue} / ${task.targetValue??1} ${task.targetUnit??''}`
}
async function refreshPanels(){
 tasks.value=date.value===today.value?await dailyApi.tasks(childId.value):await api<DailyTask[]>({url:`/api/v1/children/${childId.value}/daily-tasks`,params:{date:date.value}})
 week.value=await dailyApi.week(childId.value)
}
async function load(){
 const version=++loadVersion,requestedChild=childId.value,requestedDate=date.value
 busy.value=true;error.value=''
 try{
  const loaded=requestedDate?await dailyApi.get(requestedChild,requestedDate):await dailyApi.today(requestedChild)
  if(version!==loadVersion)return
  record.value=loaded
  if(!requestedDate){date.value=loaded.recordDate;today.value=loaded.recordDate}
  await refreshPanels()
 }catch{if(version===loadVersion)error.value='加载失败，请重试'}finally{if(version===loadVersion)busy.value=false}
}
function change<K extends keyof DailyRecord>(field:K,value:DailyRecord[K]){
 if(!record.value||!canWrite.value||busy.value)return
 record.value[field]=value;pending[field]=value;saveState.value='待保存'
 if(timer)clearTimeout(timer)
 timer=setTimeout(()=>void flush(),450)
}
function add(field:typeof numeric[number]['field'],amount:number,max:number){change(field,Math.min(max,Math.max(0,(record.value?.[field]??0)+amount)))}
async function flush():Promise<boolean>{
 if(timer)clearTimeout(timer)
 if(inflight){if(!await inflight)return false}
 if(!Object.keys(pending).length)return true
 const patch=pending;pending={};saveState.value='保存中'
 inflight=(async()=>{
  try{
   const saved=await dailyApi.patch(childId.value,date.value,patch)
   record.value={...saved,...pending};saveState.value='已保存';error.value=''
   await refreshPanels().catch(()=>{error.value='已保存，但任务汇总刷新失败，请重新加载'});return true
  }catch{pending={...patch,...pending};saveState.value='保存失败';error.value='记录尚未保存，请重试';return false}
 })()
 const ok=await inflight;inflight=null
 if(ok&&Object.keys(pending).length)return flush()
 return ok
}
async function move(amount:number){
 if(busy.value||!date.value)return
 if(!await flush())return
 const d=new Date(date.value+'T00:00:00Z');d.setUTCDate(d.getUTCDate()+amount)
 const next=d.toISOString().slice(0,10)
 if(next<=today.value){date.value=next;await load()}
}
async function goToday(){if(!busy.value&&today.value&&await flush()){date.value=today.value;await load()}}
async function taskStatus(task:DailyTask,status:string){if(!canWrite.value)return;await dailyApi.taskStatus(childId.value,task.id,status,status==='COMPLETED'?task.targetValue:undefined);await refreshPanels()}
onBeforeRouteLeave(flush);onBeforeRouteUpdate(flush)
onMounted(async()=>{await children.load();await load()})
watch(childId,async()=>{date.value='';pending={};await load()})
</script>
<template>
 <div>
  <div class="title-row"><div><h1 class="page-title">{{children.children.find(c=>c.childId===childId)?.name}} · 每日记录</h1><p class="page-subtitle">{{date}} · {{saveState}}</p></div>
   <div class="daily-actions"><el-button :disabled="busy" @click="move(-1)">上一天</el-button><el-button @click="goToday">今天</el-button><el-button :disabled="date>=today||busy" @click="move(1)">下一天</el-button><router-link :to="`/app/children/${childId}/daily-settings`"><el-button>任务与提醒设置</el-button></router-link></div>
  </div>
  <el-alert v-if="error" :title="error" type="error" :closable="false"><el-button @click="saveState==='保存失败'?flush():load()">{{ uiText('重试', 'Retry') }}</el-button></el-alert>
  <el-alert v-if="!canWrite" title="只读模式" type="info" :closable="false"/>
  <div v-if="record" v-loading="busy" class="daily-layout">
   <main>
    <section class="soft-card daily-card"><h3>{{ uiText('饮食', 'Meals') }}</h3><div class="meal-row">
     <div v-for="item in mealFields" :key="item.field"><span>{{item.name}}</span><el-select :disabled="!canWrite||busy" :model-value="record[item.field]" @change="v=>change(item.field,v)"><el-option v-for="(name,value) in meals" :key="value" :value="value" :label="name"/></el-select></div>
    </div><div class="quick-grid">
     <div v-for="item in numeric.slice(0,3)" :key="item.field"><b>{{item.name}}</b><span>{{record[item.field]??'未记录'}} {{labelOrText(item.unit)}}</span><el-input-number :disabled="!canWrite||busy" :model-value="record[item.field]" :min="0" :max="item.max" @change="v=>v!=null&&change(item.field,Number(v))"/><div class="daily-actions"><el-button v-for="step in item.steps" :key="step" :disabled="!canWrite||busy" size="small" @click="add(item.field,step,item.max)">{{step>0?'+':''}}{{step}}</el-button></div></div>
     <div v-for="item in [{field:'fruitStatus',name:'水果'},{field:'vegetableStatus',name:'蔬菜'}] as const" :key="item.field"><b>{{item.name}}</b><el-select :disabled="!canWrite||busy" :model-value="record[item.field]" @change="v=>change(item.field,v)"><el-option v-for="(name,value) in meals" :key="value" :label="name" :value="value"/></el-select></div>
    </div></section>
    <section class="soft-card daily-card"><h3>{{ uiText('活动', 'Activity') }}</h3><router-link :to="`/app/children/${childId}/activity`">打开运动与屏幕记录</router-link><div class="quick-grid"><div v-for="item in numeric.slice(3,6)" :key="item.field"><b>{{item.name}}</b><small v-if="activityOwned(item.field)" class="muted">由活动模块汇总，请修改来源记录</small><span>{{record[item.field]??'未记录'}} 分钟</span><el-input-number :disabled="!canWrite||busy||activityOwned(item.field)" :model-value="record[item.field]" :min="0" :max="1440" @change="v=>v!=null&&change(item.field,Number(v))"/><div class="daily-actions"><el-button v-for="step in item.steps" :key="step" :disabled="!canWrite||busy||activityOwned(item.field)" size="small" @click="add(item.field,step,1440)">+{{step}}</el-button></div></div></div></section>
    <section class="soft-card daily-card"><h3>{{ uiText('睡眠', 'Sleep') }}</h3><router-link :to="`/app/children/${childId}/sleep`">打开专业睡眠记录</router-link><p v-if="record.sleepSourceType==='SLEEP'" class="muted">由专业睡眠记录汇总，总睡眠已包含午睡。请在睡眠模块修改。</p><div class="quick-grid"><div v-for="item in numeric.slice(6)" :key="item.field"><b>{{item.field==='sleepMinutes'&&record.sleepMinutesBasis==='TOTAL'?'总睡眠（含午睡）':item.name}}</b><span>{{durations(record[item.field])}}</span><el-input-number :disabled="!canWrite||busy||record.sleepSourceType==='SLEEP'" :model-value="record[item.field]" :min="0" :max="item.max" :step="15" @change="v=>v!=null&&change(item.field,Number(v))"/></div></div></section>
    <section class="soft-card daily-card"><h3>{{ uiText('身体状态', 'Physical condition') }}</h3><div class="form-grid">
     <el-form-item v-for="item in [{field:'appetiteLevel',name:'食欲'},{field:'energyLevel',name:'精神'},{field:'moodLevel',name:'心情'}] as const" :key="item.field" :label="item.name"><el-select :disabled="!canWrite||busy||healthOwned(item.field)" :model-value="record[item.field]??'NOT_RECORDED'" @change="v=>change(item.field,v)"><el-option v-for="(name,value) in levels" :key="value" :label="name" :value="value"/></el-select></el-form-item>
     <el-form-item label="排便"><el-select :disabled="!canWrite||busy||healthOwned('stoolStatus')" :model-value="record.stoolStatus" @change="v=>change('stoolStatus',v)"><el-option v-for="(name,value) in stools" :key="value" :label="name" :value="value"/></el-select></el-form-item>
    </div><el-collapse><el-collapse-item title="症状、体温、加餐与备注" name="details">
     <div class="form-grid"><el-form-item label="有症状"><span v-if="record.hasSymptom==null" class="muted">未记录</span><el-radio-group :disabled="!canWrite||busy||healthOwned('hasSymptom')" :model-value="record.hasSymptom??undefined" @change="v=>change('hasSymptom',Boolean(v))"><el-radio-button :value="false">无症状</el-radio-button><el-radio-button :value="true">有症状</el-radio-button></el-radio-group></el-form-item><el-form-item label="发热"><span v-if="record.hasFever==null" class="muted">未记录</span><el-radio-group :disabled="!canWrite||busy||healthOwned('hasFever')" :model-value="record.hasFever??undefined" @change="v=>change('hasFever',Boolean(v))"><el-radio-button :value="false">未发热</el-radio-button><el-radio-button :value="true">发热</el-radio-button></el-radio-group></el-form-item><el-form-item label="体温 ℃（专业记录：当日最高）"><el-input-number :disabled="!canWrite||busy||healthOwned('temperatureCelsius')" :model-value="record.temperatureCelsius" :min="30" :max="45" :step="0.1" @change="v=>v!=null&&change('temperatureCelsius',Number(v))"/></el-form-item><el-form-item label="排便次数"><el-input-number :disabled="!canWrite||busy||healthOwned('stoolCount')" :model-value="record.stoolCount" :min="0" :max="20" @change="v=>v!=null&&change('stoolCount',Number(v))"/></el-form-item>
     <el-form-item v-for="item in [{field:'morningSnackStatus',name:'上午加餐'},{field:'afternoonSnackStatus',name:'下午加餐'},{field:'eveningSnackStatus',name:'晚间加餐'}] as const" :key="item.field" :label="item.name"><el-select :disabled="!canWrite||busy" :model-value="record[item.field]??'NOT_RECORDED'" @change="v=>change(item.field,v)"><el-option v-for="(name,value) in meals" :key="value" :label="name" :value="value"/></el-select></el-form-item></div>
     <el-input v-if="record.hasSymptom" :disabled="!canWrite||busy" :model-value="record.symptomNote" placeholder="家庭观察到的症状" maxlength="1000" @input="v=>change('symptomNote',v)"/><el-input :disabled="!canWrite||busy" :model-value="record.remark" type="textarea" maxlength="2000" :placeholder="uiText('备注', 'Notes')" @input="v=>change('remark',v)"/>
    </el-collapse-item></el-collapse><el-button v-if="canWrite" type="primary" @click="change('recordStatus','COMPLETED');flush()">完成本日记录</el-button></section>
   </main>
   <aside>
    <section class="soft-card"><h3>{{date===today?'今日':'当日'}}任务 · {{tasks.filter(t=>t.taskStatus==='COMPLETED').length}} / {{tasks.length}}</h3>
     <div v-for="task in tasks" :key="task.id" class="task-row"><el-checkbox :disabled="!canWrite||task.taskType==='PICKUP'" :model-value="task.taskStatus==='COMPLETED'" @change="v=>taskStatus(task,v?'COMPLETED':'PENDING')"/><div><b>{{task.title}}</b><p class="muted">{{taskProgress(task)}} {{task.taskStatus==='SKIPPED'?'已跳过':''}}</p><el-button v-if="task.taskType!=='PICKUP'" :disabled="!canWrite||busy" link @click="taskStatus(task,'SKIPPED')">跳过</el-button><router-link v-else :to="`/app/children/${childId}/pickup`">查看接送</router-link><el-popover trigger="click" :content="task.description||'按目标完成本日关注事项'"><template #reference><el-button link>详情</el-button></template></el-popover></div></div>
     <el-empty v-if="!tasks.length" description="暂无任务"/>
    </section>
    <section v-if="week" class="soft-card week-card"><h3>{{ uiText('最近 7 天', 'Last 7 days') }}</h3><p class="muted">最近7天仅记录 {{week.recordedDays}} 天</p><div><span>手工夜间睡眠均值（{{week.sleepSampleDays}}天样本）</span><b>{{durations(week.averageSleepMinutes)}}</b></div><div><span>平均运动</span><b>{{week.averageExerciseMinutes==null?'未记录':Math.round(week.averageExerciseMinutes)+'分钟'}}</b></div><div><span>平均户外</span><b>{{week.averageOutdoorMinutes==null?'未记录':Math.round(week.averageOutdoorMinutes)+'分钟'}}</b></div><div><span>平均屏幕</span><b>{{week.averageScreenMinutes==null?'未记录':Math.round(week.averageScreenMinutes)+'分钟'}}</b></div><div><span>水果</span><b>{{week.fruitDays}} / 7 天</b></div><div><span>蔬菜</span><b>{{week.vegetableDays}} / 7 天</b></div><div><span>任务完成率</span><b>{{week.taskCompletionRate==null?'暂无任务':Math.round(week.taskCompletionRate*100)+'%'}}</b></div></section>
   </aside>
  </div>
 </div>
</template>
<style scoped>
.daily-actions{display:flex;gap:6px;flex-wrap:wrap}.daily-actions .el-button+.el-button{margin-left:0}.quick-grid>div{min-width:0;gap:10px}.el-input-number{max-width:100%}.task-row{align-items:flex-start}.task-row p{margin:4px 0}.el-collapse{margin-bottom:18px}.el-textarea{margin-top:12px}
@media(max-width:600px){.daily-layout>aside{display:contents}.daily-layout>main{order:2}.daily-layout>aside>section:first-child{order:1}.daily-layout>aside>.week-card{order:3}}
</style>
