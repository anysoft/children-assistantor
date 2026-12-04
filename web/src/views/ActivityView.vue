<script setup lang="ts">
import { t as uiText } from '@/utils/language'
import {computed,reactive,ref,watch} from 'vue'
import {useRoute} from 'vue-router'
import {ElMessage,ElMessageBox} from 'element-plus'
import {childApi} from '@/api'
import {activityApi,activityMinutes,intensityLabels,deviceLabels,usageLabels,targetLabels} from '@/api/activity'
import type {ActivityDay,ActivityType,ActivitySession,ScreenSession,ActivityTrend,TargetType} from '@/api/activity'
import type {Child} from '@/types'
import {useChildrenStore} from '@/stores/children'
import {useAuthStore} from '@/stores/auth'
import ActivityTrendChart from '@/components/ActivityTrendChart.vue'
const route=useRoute(),children=useChildrenStore(),auth=useAuthStore(),childId=computed(()=>String(route.params.childId))
const canWrite=computed(()=>['CHILD_OWNER','CHILD_ADMIN','GUARDIAN'].includes(children.children.find(c=>c.childId===childId.value)?.memberRole||''))
const loading=ref(true),saving=ref(false),error=ref(''),tab=ref<'activity'|'outdoor'|'screen'>('activity'),date=ref(''),period=ref('7d')
const day=ref<ActivityDay>(),profile=ref<Child>(),types=ref<ActivityType[]>([]),trend=ref<ActivityTrend>(),editing=ref<EntityId>()
const activityRows=ref<ActivitySession[]>([]),screenRows=ref<ScreenSession[]>([]),page=ref(1),total=ref(0)
const favorites=ref<EntityId[]>([]),recent=ref<EntityId[]>([])
const filters=reactive({from:'',to:'',activityType:'',intensity:'',mvpa:false})
const form=reactive({activityTypeId:'',activityDate:'',durationMinutes:30,intensityLevel:'MODERATE',isOutdoor:false,precise:false,startedAt:'',endedAt:'',locationText:'',remark:'',deviceType:'TV',usageType:'VIDEO',isEducational:false,isBackgroundScreen:false,reportedZero:false})
const preferenceKey=computed(()=>`children-assistantor:activity:${auth.user?.id}:${childId.value}`)
const sortedTypes=computed(()=>[...types.value].sort((a,b)=>Number(favorites.value.includes(b.id))-Number(favorites.value.includes(a.id))||Number(recent.value.includes(b.id))-Number(recent.value.includes(a.id))||a.sortOrder-b.sortOrder))
const age=computed(()=>{if(!profile.value?.birthday||!day.value)return '';const birth=profile.value.birthday.split('-').map(Number),now=day.value.childLocalDate.split('-').map(Number);let months=(now[0]!-birth[0]!)*12+now[1]!-birth[1]!-(now[2]!<birth[2]!?1:0);months=Math.max(0,months);return `${Math.floor(months/12)}岁${months%12}个月`})
const cards=[['exerciseMinutes','运动','EXERCISE'],['mvpaMinutes','中高强度活动','MVPA'],['outdoorMinutes','户外','OUTDOOR'],['screenMinutes','主动屏幕','SCREEN_MAX']] as const
let generation=0,historyGeneration=0,trendGeneration=0
const referenceMinutes=(value?:number)=>value==null?'未提供数值':activityMinutes(value)
function preferences(){try{const value=JSON.parse(localStorage.getItem(preferenceKey.value)||'{}');favorites.value=Array.isArray(value.favorites)?value.favorites.filter((v:unknown)=>typeof v==='string'):[];recent.value=Array.isArray(value.recent)?value.recent.filter((v:unknown)=>typeof v==='string'):[]}catch{favorites.value=[];recent.value=[]}}
function persistPreferences(){localStorage.setItem(preferenceKey.value,JSON.stringify({favorites:favorites.value,recent:recent.value}))}
function favorite(id:EntityId){favorites.value=favorites.value.includes(id)?favorites.value.filter(v=>v!==id):[...favorites.value,id];persistPreferences()}
function chooseType(id:EntityId){const t=types.value.find(t=>t.id===id);form.activityTypeId=id;if(t){form.intensityLevel=t.defaultIntensity;form.isOutdoor=tab.value==='outdoor'||t.isOutdoorDefault}}
function reset(){editing.value=undefined;Object.assign(form,{activityDate:date.value||day.value?.childLocalDate||'',durationMinutes:30,precise:false,startedAt:'',endedAt:'',locationText:'',remark:'',deviceType:'TV',usageType:'VIDEO',isEducational:false,isBackgroundScreen:false,reportedZero:false});const type=tab.value==='outdoor'?types.value.find(t=>t.activityCode==='OUTDOOR_GENERAL'):sortedTypes.value[0];if(type)chooseType(type.id)}
async function loadHistory(){const run=++historyGeneration,id=childId.value;const params={page:page.value,size:10,from:filters.from||undefined,to:filters.to||undefined,activityType:filters.activityType||undefined,intensity:filters.intensity||undefined,outdoor:tab.value==='outdoor'?true:undefined,mvpa:filters.mvpa?true:undefined};if(tab.value==='screen'){const result=await activityApi.screens(id,params);if(run!==historyGeneration||id!==childId.value)return;screenRows.value=result.records;total.value=result.total}else{const result=await activityApi.activities(id,params);if(run!==historyGeneration||id!==childId.value)return;activityRows.value=result.records;total.value=result.total}}
async function load(){const run=++generation,id=childId.value;loading.value=true;error.value='';try{await children.load();const [d,t,p]=await Promise.all([activityApi.day(id,date.value||'today'),activityApi.types(id),childApi.get(id)]);if(run!==generation)return;day.value=d;types.value=t;profile.value=p;date.value=d.date;preferences();if(!editing.value)reset();const data=await activityApi.trend(id,period.value,date.value);if(run!==generation)return;trend.value=data;await loadHistory()}catch{if(run===generation)error.value='活动数据加载失败，请重试'}finally{if(run===generation)loading.value=false}}
async function changeTab(value:'activity'|'outdoor'|'screen'){if(saving.value)return;tab.value=value;page.value=1;reset();await loadHistory()}
async function refreshTrend(){const run=++trendGeneration,id=childId.value,selectedDate=date.value;const value=await activityApi.trend(id,period.value,selectedDate);if(run===trendGeneration&&id===childId.value&&selectedDate===date.value)trend.value=value}
async function save(){
 if(!canWrite.value)return
 const id=childId.value,currentTab=tab.value,entry=editing.value
 if(!form.activityDate||(!form.precise&&form.durationMinutes<1)){ElMessage.warning('请填写日期和有效分钟数');return}
 if(form.precise&&(!form.startedAt||!form.endedAt)){ElMessage.warning('请填写开始与结束时间');return}
 saving.value=true
 try{
  const common={startedAt:form.precise?form.startedAt:null,endedAt:form.precise?form.endedAt:null,durationMinutes:form.durationMinutes,remark:form.remark||null}
  let recordedDate:string
  if(currentTab==='screen'){
   const saved=await activityApi.saveScreen(id,{...common,screenDate:form.activityDate,deviceType:form.deviceType,usageType:form.usageType,isEducational:form.isEducational,isBackgroundScreen:form.isBackgroundScreen,reportedZero:false},entry)
   recordedDate=saved.screenDate
  }else{
   const saved=await activityApi.saveActivity(id,{...common,activityDate:form.activityDate,activityTypeId:form.activityTypeId,intensityLevel:form.intensityLevel,isOutdoor:form.isOutdoor,locationText:form.locationText||null},entry)
   recordedDate=saved.activityDate
   if(id===childId.value){recent.value=[saved.activityTypeId,...recent.value.filter(v=>v!==saved.activityTypeId)].slice(0,6);persistPreferences()}
  }
  // Precise records belong to their server-resolved local start date, not the quick-date input.
  if(id===childId.value){date.value=recordedDate;editing.value=undefined;ElMessage.success('记录已保存，汇总和任务已更新');await load()}
 }finally{saving.value=false}
}
async function reportZero(){try{await ElMessageBox.confirm(`确认 ${date.value} 没有主动使用屏幕？未记录不等于零。`,'明确报告零屏幕',{confirmButtonText:'确认记录',cancelButtonText:'取消'})}catch{return}const id=childId.value;saving.value=true;try{await activityApi.saveScreen(id,{deviceType:'OTHER',usageType:'OTHER',screenDate:date.value,durationMinutes:0,isEducational:false,isBackgroundScreen:false,reportedZero:true});if(id===childId.value){ElMessage.success('零屏幕观察已记录');await load()}}finally{saving.value=false}}
function editActivity(row:ActivitySession){tab.value=row.isOutdoor?'outdoor':'activity';editing.value=row.id;Object.assign(form,{activityTypeId:row.activityTypeId,activityDate:row.activityDate,durationMinutes:row.durationMinutes,intensityLevel:row.intensityLevel,isOutdoor:row.isOutdoor,precise:!!row.startedAt,startedAt:row.startedAt||'',endedAt:row.endedAt||'',locationText:row.locationText||'',remark:row.remark||'',reportedZero:false});window.scrollTo({top:0,behavior:'smooth'})}
function editScreen(row:ScreenSession){tab.value='screen';editing.value=row.id;Object.assign(form,{activityDate:row.screenDate,durationMinutes:Math.max(1,row.durationMinutes),deviceType:row.deviceType,usageType:row.usageType,isEducational:row.isEducational,isBackgroundScreen:row.isBackgroundScreen,precise:!!row.startedAt,startedAt:row.startedAt||'',endedAt:row.endedAt||'',remark:row.remark||'',reportedZero:false});window.scrollTo({top:0,behavior:'smooth'})}
async function remove(id:EntityId,screen:boolean){
 if(saving.value||loading.value)return
 saving.value=true
 try{
  try{await ElMessageBox.confirm('删除后将重新计算当日汇总、任务和时间轴。','删除记录',{type:'warning',confirmButtonText:'删除',cancelButtonText:'取消'})}catch{return}
  const child=childId.value
  await(screen?activityApi.removeScreen(id):activityApi.removeActivity(id))
  if(child===childId.value)await load()
 }finally{saving.value=false}
}
function target(type:TargetType){return day.value?.targets.find(t=>t.targetType===type)?.targetValueMinutes}
function screenRemaining(){const actual=day.value?.summary?.screenMinutes,maximum=target('SCREEN_MAX');return actual==null||maximum==null?'':actual<=maximum?`剩余 ${maximum-actual} 分钟`:`超出 ${actual-maximum} 分钟`}
watch(childId,()=>{date.value='';editing.value=undefined;page.value=1;day.value=undefined;trend.value=undefined;activityRows.value=[];screenRows.value=[];void load()},{immediate:true})
</script>
<template><div>
 <div class="title-row"><div><h1 class="page-title">{{profile?.name}} · 活动与屏幕</h1><p class="page-subtitle">{{age}} · {{day?.timezone}} · 独立统计运动、户外和屏幕时间</p></div><router-link :to="`/app/children/${childId}/activity/settings`"><el-button>{{ uiText('活动目标与提醒', 'Activity goals and reminders') }}</el-button></router-link></div>
 <el-alert v-if="error" :title="error" type="error" :closable="false"><el-button @click="load">{{ uiText('重试', 'Retry') }}</el-button></el-alert>
 <div class="activity-toolbar"><el-date-picker v-model="date" :clearable="false" value-format="YYYY-MM-DD" :disabled="loading||saving" @change="load"/><span class="muted">查看日期（儿童当地时间）</span></div>
 <div class="activity-metrics" v-if="day"><section v-for="[field,label,type] in cards" :key="field" class="soft-card"><span>{{label}}</span><strong>{{activityMinutes(day.summary?.[field])}}</strong><small v-if="target(type)!=null">家庭{{type==='SCREEN_MAX'?'上限':'目标'}} {{target(type)}} 分钟</small><small v-if="field==='screenMinutes'">{{screenRemaining()}}</small></section></div>
 <p v-if="day?.summary?.activityContainsEstimates||day?.summary?.screenContainsEstimates" class="muted">含仅时长的估算记录：无法精确识别时间重叠，累计值可能有误差。</p>
 <p v-if="day">总活动 {{activityMinutes(day.summary?.totalActivityMinutes)}}：运动与户外可重叠，不将两者直接相加。</p>
 <section class="soft-card activity-section"><div class="activity-toolbar"><el-button :type="tab==='activity'?'primary':'default'" :disabled="saving" @click="changeTab('activity')">+ 运动</el-button><el-button :type="tab==='outdoor'?'primary':'default'" :disabled="saving" @click="changeTab('outdoor')">+ 户外</el-button><el-button :type="tab==='screen'?'primary':'default'" :disabled="saving" @click="changeTab('screen')">+ 屏幕</el-button></div>
 <el-alert v-if="!canWrite" title="只读模式，可查看记录与趋势" type="info" :closable="false"/>
 <el-form v-if="canWrite&&!loading" :key="`${tab}:${saving}`" label-position="top" :disabled="saving" @submit.prevent="save">
  <h3>{{editing?'编辑记录':'快速记录'}} · {{tab==='screen'?'屏幕':tab==='outdoor'?'户外':'运动'}}</h3>
  <template v-if="tab!=='screen'"><div class="activity-toolbar"><template v-for="item in sortedTypes.slice(0,6)" :key="item.id"><el-button size="small" :type="form.activityTypeId===item.id?'primary':'default'" @click="chooseType(item.id)">{{item.nameCn}}</el-button></template></div>
   <div class="form-grid"><el-form-item label="活动类型"><el-select v-model="form.activityTypeId" filterable @change="chooseType"><el-option v-for="item in sortedTypes" :key="item.id" :value="item.id" :label="(favorites.includes(item.id)?'★ ':'')+item.nameCn"/></el-select><el-button link @click="favorite(form.activityTypeId)">{{favorites.includes(form.activityTypeId)?'取消收藏':'收藏此类型'}}</el-button></el-form-item><el-form-item label="强度"><el-select v-model="form.intensityLevel"><el-option v-for="(label,value) in intensityLabels" :key="value" :value="value" :label="label"/></el-select></el-form-item></div>
   <el-form-item label="是否户外"><el-switch v-model="form.isOutdoor"/></el-form-item>
  </template>
  <div v-else class="form-grid"><el-form-item label="设备"><el-select v-model="form.deviceType"><el-option v-for="(label,value) in deviceLabels" :key="value" :value="value" :label="label"/></el-select></el-form-item><el-form-item label="用途"><el-select v-model="form.usageType"><el-option v-for="(label,value) in usageLabels" :key="value" :value="value" :label="label"/></el-select></el-form-item><el-checkbox v-model="form.isEducational">教育用途（仍计入主动总量）</el-checkbox><el-checkbox v-model="form.isBackgroundScreen">背景屏幕（不计主动总量）</el-checkbox></div>
  <div class="form-grid"><el-form-item label="记录日期"><el-date-picker v-model="form.activityDate" :clearable="false" value-format="YYYY-MM-DD"/></el-form-item><el-form-item label="分钟"><el-input-number v-model="form.durationMinutes" :min="1" :max="1440" :disabled="form.precise||saving"/></el-form-item></div>
  <div class="activity-toolbar"><el-button v-for="minutes in [15,30,45,60]" :key="minutes" :disabled="form.precise||saving" @click="form.durationMinutes=minutes">{{minutes}} 分钟</el-button></div>
  <el-collapse><el-collapse-item title="精确时间、地点与备注（可选）"><el-checkbox v-model="form.precise">填写开始和结束时间，由系统计算时长</el-checkbox><div v-if="form.precise" class="form-grid"><el-form-item label="开始时间"><el-date-picker v-model="form.startedAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss"/></el-form-item><el-form-item label="结束时间"><el-date-picker v-model="form.endedAt" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss"/></el-form-item></div><el-form-item v-if="tab!=='screen'" label="地点"><el-input v-model="form.locationText" maxlength="255"/></el-form-item><el-form-item :label="uiText('备注', 'Notes')"><el-input v-model="form.remark" maxlength="2000" type="textarea"/></el-form-item></el-collapse-item></el-collapse>
  <div class="activity-toolbar"><el-button type="primary" :loading="saving" native-type="submit">{{editing?'保存修改':'保存记录'}}</el-button><el-button v-if="editing" @click="reset">取消编辑</el-button><el-button v-if="tab==='screen'&&!editing" :disabled="saving" @click="reportZero">明确报告当天零屏幕</el-button></div>
 </el-form></section>
 <section v-if="tab==='screen'&&day" class="soft-card activity-section"><h3>{{ uiText('主动与背景屏幕', 'Active and background screen time') }}</h3><p>主动总量 {{activityMinutes(day.summary?.screenMinutes)}} · 其中教育 {{activityMinutes(day.summary?.educationalScreenMinutes)}} · 背景 {{activityMinutes(day.summary?.backgroundScreenMinutes)}}</p><p class="muted">精确记录按区间合并；教育已包含在主动总量中，背景另计。零屏幕观察不是“未记录”。</p></section>
 <section class="soft-card activity-section"><h3>{{ uiText('记录历史', 'History') }}</h3><el-collapse><el-collapse-item title="筛选日期与活动类型"><div class="form-grid"><el-form-item label="从"><el-date-picker v-model="filters.from" value-format="YYYY-MM-DD"/></el-form-item><el-form-item label="至"><el-date-picker v-model="filters.to" value-format="YYYY-MM-DD"/></el-form-item><template v-if="tab!=='screen'"><el-form-item label="活动类型"><el-select v-model="filters.activityType" clearable><el-option v-for="item in types" :key="item.id" :value="item.id" :label="item.nameCn"/></el-select></el-form-item><el-form-item label="强度"><el-select v-model="filters.intensity" clearable><el-option v-for="(label,value) in intensityLabels" :key="value" :value="value" :label="label"/></el-select></el-form-item><el-checkbox v-model="filters.mvpa">仅 MVPA</el-checkbox></template></div><el-button @click="page=1;loadHistory()">查询记录</el-button></el-collapse-item></el-collapse>
  <el-table v-if="tab!=='screen'" :data="activityRows"><el-table-column prop="activityDate" :label="uiText('日期', 'Date')" min-width="110"/><el-table-column prop="activityTypeName" :label="uiText('活动', 'Activity')" min-width="100"/><el-table-column label="分钟" width="80"><template #default="{row}">{{row.durationMinutes}}</template></el-table-column><el-table-column label="属性" min-width="170"><template #default="{row}">{{intensityLabels[row.intensityLevel]}} {{row.isOutdoor?'· 户外':''}} {{row.isMvpa?'· MVPA':''}} {{row.dataQuality==='ESTIMATED'?'· 估算':''}}</template></el-table-column><el-table-column v-if="canWrite" :label="uiText('操作', 'Actions')" width="120" fixed="right"><template #default="{row}"><el-button :disabled="loading||saving" link @click="editActivity(row)">{{ uiText('编辑', 'Edit') }}</el-button><el-button :disabled="loading||saving" link type="danger" @click="remove(row.id,false)">{{ uiText('删除', 'Delete') }}</el-button></template></el-table-column></el-table>
  <el-table v-else :data="screenRows"><el-table-column prop="screenDate" :label="uiText('日期', 'Date')" min-width="110"/><el-table-column label="设备 / 用途" min-width="150"><template #default="{row}">{{row.reportedZero?'明确零屏幕':deviceLabels[row.deviceType]+' / '+usageLabels[row.usageType]}}</template></el-table-column><el-table-column prop="durationMinutes" label="分钟" width="80"/><el-table-column label="属性" min-width="150"><template #default="{row}">{{row.isBackgroundScreen?'背景':'主动'}} {{row.isEducational?'· 教育':''}} {{row.dataQuality==='ESTIMATED'?'· 估算':''}}</template></el-table-column><el-table-column v-if="canWrite" :label="uiText('操作', 'Actions')" width="120" fixed="right"><template #default="{row}"><el-button v-if="!row.reportedZero" :disabled="loading||saving" link @click="editScreen(row)">{{ uiText('编辑', 'Edit') }}</el-button><el-button :disabled="loading||saving" link type="danger" @click="remove(row.id,true)">{{ uiText('删除', 'Delete') }}</el-button></template></el-table-column></el-table>
  <el-pagination v-model:current-page="page" :total="total" :page-size="10" layout="prev,pager,next" @current-change="loadHistory"/>
 </section>
 <section v-if="trend" class="soft-card activity-section"><div class="title-row"><h3>{{ uiText('活动趋势', 'Activity trends') }}</h3><el-radio-group v-model="period" @change="refreshTrend"><el-radio-button value="7d">7天</el-radio-button><el-radio-button value="30d">30天</el-radio-button><el-radio-button value="90d">90天</el-radio-button></el-radio-group></div><p>活动 {{trend.validActivityDays}} 天有效记录 · 主动屏幕 {{trend.validScreenDays}} 天有效记录，缺失日期不补零。</p><ActivityTrendChart :trend="trend"/><div class="activity-metrics"><div v-for="[field,label] in [['averageExerciseMinutes','运动'],['averageMvpaMinutes','MVPA'],['averageOutdoorMinutes','户外'],['averageScreenMinutes','屏幕']] as const" :key="field"><b>{{label}}均值</b><p>{{activityMinutes(trend[field].average)}}（{{trend[field].sampleDays}}天）</p></div></div>
 <p>活动种类 {{trend.activityDiversityCount}}（仅描述记录结构） · 最长连续低于家庭活动目标 {{trend.longestLowActivityStreak}} 天 · 最长连续屏幕超限 {{trend.longestScreenOverStreak}} 天</p>
 <div class="activity-toolbar"><el-tag v-for="item in trend.activityTypes" :key="item.activityTypeId">{{item.name}} {{item.sessions}}次</el-tag></div>
 <p v-for="(result,type) in trend.targetAttainment" :key="type">{{targetLabels[type]}}家庭目标：{{result.sampleDays?`${result.metDays}/${result.sampleDays}天达标`:'暂无可比较记录'}}</p>
 <p>工作日 / 周末户外均值：{{activityMinutes(trend.weekdayOutdoorMinutes.average)}} / {{activityMinutes(trend.weekendOutdoorMinutes.average)}}；屏幕：{{activityMinutes(trend.weekdayScreenMinutes.average)}} / {{activityMinutes(trend.weekendScreenMinutes.average)}}</p>
 <el-table :data="trend.weeks"><el-table-column label="周区间" min-width="190"><template #default="{row}">{{row.from}} — {{row.to}}</template></el-table-column><el-table-column v-for="[field,label] in [['averageExerciseMinutes','运动均值'],['averageMvpaMinutes','MVPA 均值'],['averageOutdoorMinutes','户外均值'],['averageScreenMinutes','屏幕均值']] as const" :key="field" :label="label" min-width="145"><template #default="{row}">{{activityMinutes(row[field].average)}}（{{row[field].sampleDays}}天）</template></el-table-column><el-table-column label="户外天数" prop="outdoorDays"/><el-table-column label="屏幕超目标天数" prop="screenOverTargetDays" min-width="150"/></el-table>
 </section>
 <section v-if="day" class="soft-card activity-section"><h3>{{ uiText('年龄参考与来源', 'Age references and sources') }}</h3><template v-if="day.reference.supported"><p>总活动 {{referenceMinutes(day.reference.range?.recommendedActivityMinutes)}} · MVPA {{referenceMinutes(day.reference.range?.recommendedMvpaMinutes)}} · 屏幕参考上限 {{referenceMinutes(day.reference.range?.recommendedScreenMaxMinutes)}}</p><p>{{day.reference.range?.mvpaBasis==='WEEKLY_DAILY_AVERAGE'?'WHO MVPA 采用每周平均每天口径，不是单日未达标判定。':'参考按年龄对应的每日口径。'}} {{day.reference.range?.note}}</p><a :href="day.reference.standard?.source" target="_blank" rel="noopener noreferrer">{{day.reference.standard?.standardCode}} {{day.reference.standard?.standardVersion}} 官方来源</a><small> · 核实日期 {{day.reference.standard?.retrievedAt}}</small></template><p v-else>{{day.reference.reason}}</p><p class="muted">未提供数值的参考不设通用阈值；家庭目标与权威参考分开，不提供医学诊断或运动处方。</p></section>
</div></template>
<style scoped>
.activity-toolbar{display:flex;align-items:center;gap:8px;flex-wrap:wrap;margin:12px 0}.activity-toolbar .el-button+.el-button{margin-left:0}.activity-section{margin-top:20px}.activity-metrics{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:12px}.activity-metrics>section{display:flex;flex-direction:column;gap:8px}.activity-metrics strong{font-size:24px}.activity-section :deep(.el-date-editor),.activity-section :deep(.el-select){width:100%;min-width:0}.activity-section :deep(.el-collapse){margin:14px 0}.activity-section :deep(.el-form-item){min-width:0}.el-pagination{margin-top:14px;max-width:100%;overflow:auto}@media(max-width:700px){.activity-metrics{grid-template-columns:repeat(2,minmax(0,1fr))}.activity-metrics strong{font-size:20px}.activity-section{padding:16px}.form-grid{grid-template-columns:minmax(0,1fr)}}
</style>
