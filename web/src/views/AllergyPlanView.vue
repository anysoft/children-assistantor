<script setup lang="ts">
import { childApi } from "@/api"
import { api } from "@/api/http"
import { t } from "@/utils/language"
import { enumLabel } from "@/utils/labels"
import{computed,reactive,ref,watch}from'vue';import{useRoute}from'vue-router';import{ElMessage}from'element-plus';import{planningApi}from'@/api/planning';import type{Allergen,Allergy,Reaction,Plan,PlanView}from'@/api/planning';import{useChildrenStore}from'@/stores/children';const route=useRoute(),store=useChildrenStore(),childId=computed(()=>String(route.params.childId)),role=computed(()=>store.children.find(c=>c.childId===childId.value)?.memberRole),manage=computed(()=>['CHILD_OWNER','CHILD_ADMIN'].includes(role.value||'')),canReact=computed(()=>['CHILD_OWNER','CHILD_ADMIN','GUARDIAN'].includes(role.value||''));const problems=ref<string[]>([]);watch(childId,()=>{problems.value=[]});const tab=ref('plan'),allergens=ref<Allergen[]>([]),allergies=ref<Allergy[]>([]),reactions=ref<Reaction[]>([]),plans=ref<Plan[]>([]),current=ref<PlanView>(),allergyDialog=ref(false),reactionDialog=ref(false);const af=reactive({allergenId:''as EntityId|'',allergyStatus:'SUSPECTED',severityLevel:'UNKNOWN',diagnosisSource:'SELF_REPORTED',avoidanceLevel:'AVOID_CONTAINS',medicalNote:''}),rf=reactive({eventAt:new Date().toISOString().slice(0,16),symptomSummary:'',severityLevel:'UNKNOWN',medicalVisitRequired:false});const name=(id:EntityId)=>allergens.value.find(a=>a.id===id)?.nameCn||'未知';async function load(){await store.load();[allergens.value,allergies.value,reactions.value,plans.value]=await Promise.all([planningApi.allergens(),planningApi.allergies(childId.value),planningApi.reactions(childId.value),planningApi.plans(childId.value)]);if(plans.value[0])current.value=await planningApi.plan(plans.value[0].id)}async function addAllergy(){await planningApi.addAllergy(childId.value,af);allergyDialog.value=false;await load()}async function reaction(){await planningApi.reaction(childId.value,{...rf,eventAt:rf.eventAt+':00'});reactionDialog.value=false;await load()}const schoolJson=ref('')
const schoolDialog=ref(false)
const importFeedback=ref('')
async function weekStart(next:boolean) {
  const child=await childApi.get(childId.value)
  const local=new Intl.DateTimeFormat('en-CA',{timeZone:child.timezone,year:'numeric',month:'2-digit',day:'2-digit'}).formatToParts(new Date())
  const part=(key:string)=>Number(local.find(p=>p.type===key)?.value)
  const date=new Date(Date.UTC(part('year'),part('month')-1,part('day')))
  date.setUTCDate(date.getUTCDate()-(date.getUTCDay()+6)%7+(next?7:0))
  return date.toISOString().slice(0,10)
}
async function generate(mealTypes:string[],next=false,date?:string) {
  const r=await planningApi.generate(childId.value,{startDate:date||await weekStart(next),days:date?1:7,mealTypes,overwriteExistingGeneratedMeals:!!date})
  problems.value=[...r.hardConstraintViolations,...r.warnings]
  if(r.success && r.plan){current.value=r.plan;ElMessage.success(t('计划已更新','Plan updated'))}
}
async function importSchool(dryRun:boolean) {
  try {
    const request=JSON.parse(schoolJson.value)
    const result=await api<object>({url:`/api/v1/children/${childId.value}/meal-plans/import-school-menu`,method:'POST',data:{...request,dryRun}})
    importFeedback.value=JSON.stringify(result,null,2)
    if(!dryRun) await load()
  } catch {ElMessage.error(t('导入失败，请检查菜单格式与日期','Import failed. Check the menu format and dates.'))}
}
const replacing=ref<EntityId>()
const replacement=ref<EntityId>()
const replacementServings=ref(1)
const recipeOptions=ref<Awaited<ReturnType<typeof planningApi.recipes>>>([])
async function chooseReplacement(id:EntityId){
  recipeOptions.value=await planningApi.recipes(childId.value)
  replacement.value=undefined
  replacing.value=id
}
async function replaceItem(){
  await api({url:`/api/v1/meal-plan-items/${replacing.value}`,method:'PUT',data:{recipeId:replacement.value,plannedServingAmount:replacementServings.value}})
  replacing.value=undefined
  current.value=await planningApi.plan(current.value!.plan.id)
}
async function lockMeal(id:EntityId,locked:boolean) {
  await api({url:`/api/v1/meal-plan-meals/${id}/${locked?'unlock':'lock'}`,method:'POST'})
  current.value=await planningApi.plan(current.value!.plan.id)
}
async function regenerate(){if(!current.value)return;const r=await planningApi.regenerate(current.value.plan.id);problems.value=r.hardConstraintViolations;if(!r.success)return;current.value=r.plan;ElMessage.success('已重新优化，锁定条目保持不变')}async function confirm(){if(current.value)current.value=await planningApi.confirm(current.value.plan.id)}async function lock(id:EntityId,v:boolean){await planningApi.lock(id,v);current.value=await planningApi.plan(current.value!.plan.id)}async function eat(id:EntityId){await planningApi.eat(id);ElMessage.success('已按计划创建实际饮食记录');current.value=await planningApi.plan(current.value!.plan.id)}watch(childId,load,{immediate:true})</script>
<template><div><div class="title-row"><div><h1 class="page-title">过敏与膳食计划</h1><p class="page-subtitle">过敏是硬约束；计划不等于实际摄入。</p></div></div><el-alert title="系统记录和过滤已知风险，不诊断过敏、不自动确认或解除过敏，也不指导家庭自行激发试验。" type="warning" :closable="false"/><el-tabs v-model="tab"><el-tab-pane label="本周食谱" name="plan"><div class="title-row"><div><h3>自动生成膳食计划</h3><p class="muted">按餐次搭配可用菜谱，缺少合适菜品时提示需要补充的类别。</p></div><div v-if="manage">
<el-button @click="generate(['BREAKFAST'])">{{t('生成本周早餐','Plan breakfasts this week')}}</el-button>
<el-button @click="generate(['BREAKFAST'],true)">{{t('生成下周早餐','Plan breakfasts next week')}}</el-button>
<el-button @click="schoolDialog=true">{{t('导入学校菜单','Import school menu')}}</el-button>
<el-button @click="generate(['DINNER'])">{{t('根据午餐生成晚餐','Plan dinners with lunch context')}}</el-button>
<el-button @click="generate(['BREAKFAST','LUNCH','DINNER'])">{{t('生成完整一周','Plan full week')}}</el-button></div></div><el-alert v-if="problems.length" :title="t('排餐提示','Planning feedback')" type="warning" :closable="false"><ul><li v-for="reason in problems" :key="reason">{{reason}}</li></ul></el-alert><el-empty v-if="!current && !problems.length" description="尚无计划"/><template v-if="current"><div class="title-row"><p>{{current.plan.startDate}} – {{current.plan.endDate}} · {{enumLabel(current.plan.planStatus)}}</p><div><el-button v-if="manage" @click="regenerate">重新优化（保留锁定项）</el-button><el-button v-if="manage&&['DRAFT','GENERATED'].includes(current.plan.planStatus)" type="success" @click="confirm">确认计划</el-button></div></div><p class="muted">{{current.plan.generationExplanation}}</p><div class="plan-days"><section v-for="d in current.days" :key="d.day.id" class="soft-card"><h3>{{d.day.planDate}}</h3><div v-for="m in d.meals" :key="m.meal.id" class="plan-meal"><b>{{enumLabel(m.meal.mealType)}} {{m.meal.plannedTime?.slice(0,5)}}</b> <small>{{m.meal.sourceType==='SCHOOL_MENU'?t('学校菜单','School menu'):m.meal.sourceType==='AUTO_GENERATED'?t('自动排餐','Generated'):t('手工安排','Manual')}}</small>
<el-button v-if="manage" link @click="lockMeal(m.meal.id,!!m.meal.locked)">{{m.meal.locked?t('解锁餐次','Unlock meal'):t('锁定餐次','Lock meal')}}</el-button>
<el-button v-if="manage && !m.meal.locked && m.meal.sourceType==='AUTO_GENERATED'" link @click="generate([m.meal.mealType],false,d.day.planDate)">{{t('重新生成此餐','Regenerate meal')}}</el-button><p v-for="i in m.items" :key="i.id">{{i.foodName||i.recipeName}} {{i.plannedMl?i.plannedMl+'ml':i.plannedGrams?i.plannedGrams+'g':i.plannedServingAmount?i.plannedServingAmount+'份':t('份量未知','Unknown portion')}} <el-button v-if="manage && !i.locked && !m.meal.locked && m.meal.sourceType!=='SCHOOL_MENU'" link @click="chooseReplacement(i.id)">{{t('替换菜品','Replace dish')}}</el-button><el-button v-if="manage && !m.meal.locked && m.meal.sourceType!=='SCHOOL_MENU'" link @click="lock(i.id,!i.locked)">{{i.locked?'解锁':'锁定'}}</el-button></p><el-button v-if="!m.meal.actualMealId" link type="primary" @click="eat(m.meal.id)">按计划记录实际摄入</el-button><span v-else>已记录实际饮食</span></div><details v-if="d.nutrition?.length"><summary>{{t('计划营养估算','Estimated planned nutrition')}}</summary>
<p v-for="n in d.nutrition" :key="n.nutrientId">#{{n.nutrientId}} · {{n.plannedAmount}} / {{n.targetAmount??'—'}} · {{n.coveragePercent}}%</p></details></section></div></template></el-tab-pane><el-tab-pane label="过敏管理" name="allergy"><div class="title-row"><h3>已知过敏原</h3><el-button v-if="manage" type="primary" @click="allergyDialog=true">添加</el-button></div><div class="cards"><article v-for="a in allergies" :key="a.id" class="soft-card"><h3>{{name(a.allergenId)}}</h3><p>{{enumLabel(a.allergyStatus)}} · {{enumLabel(a.severityLevel)}}</p><p>{{enumLabel(a.avoidanceLevel)}}</p><el-button v-if="manage" link type="danger" @click="planningApi.removeAllergy(childId,a.id).then(load)">删除</el-button></article></div><div class="title-row"><h3>反应事件（不自动诊断）</h3><el-button v-if="canReact" @click="reactionDialog=true">记录观察</el-button></div><p v-for="r in reactions" :key="r.id">{{r.eventAt}} · {{r.symptomSummary}} · {{enumLabel(r.severityLevel)}}</p></el-tab-pane></el-tabs>
<el-dialog :model-value="!!replacing" @close="replacing=undefined" :title="t('替换菜品','Replace dish')">
<el-select v-model="replacement" filterable><el-option v-for="r in recipeOptions" :key="r.id" :value="r.id" :label="r.nameCn"/></el-select>
<el-input-number v-model="replacementServings" :min="0.01" :precision="2"/>
<template #footer><el-button :disabled="!replacement" @click="replaceItem">{{t('保存','Save')}}</el-button></template></el-dialog>
<el-dialog v-model="schoolDialog" :title="t('学校菜单 JSON','School menu JSON')">
<el-input v-model="schoolJson" type="textarea" :rows="10" placeholder='{"startDate":"2026-12-14","endDate":"2026-12-20","days":[{"date":"2026-12-14","meals":[{"mealType":"LUNCH","items":[{"recipeName":"番茄炒蛋"}]}]}]}'/>
<pre>{{importFeedback}}</pre><template #footer><el-button @click="importSchool(true)">{{t('预览','Preview')}}</el-button><el-button @click="importSchool(false)">{{t('导入','Import')}}</el-button></template></el-dialog>
<el-dialog v-model="allergyDialog" title="添加过敏档案"><el-form label-position="top"><el-form-item label="过敏原"><el-select v-model="af.allergenId"><el-option v-for="a in allergens" :key="a.id" :label="a.nameCn" :value="a.id"/></el-select></el-form-item><el-form-item label="状态"><el-select v-model="af.allergyStatus"><el-option v-for="x in ['SUSPECTED','CONFIRMED','UNKNOWN']" :key="x" :label="enumLabel(x)" :value="x"/></el-select></el-form-item><el-form-item label="回避策略"><el-select v-model="af.avoidanceLevel"><el-option v-for="x in ['STRICT','AVOID_CONTAINS','AVOID_CONTAINS_AND_MAY_CONTAIN','CUSTOM']" :key="x" :label="enumLabel(x)" :value="x"/></el-select></el-form-item></el-form><template #footer><el-button @click="allergyDialog=false">取消</el-button><el-button type="primary" @click="addAllergy">保存</el-button></template></el-dialog><el-dialog v-model="reactionDialog" title="记录反应事件"><el-form label-position="top"><el-form-item label="时间"><el-input v-model="rf.eventAt" type="datetime-local"/></el-form-item><el-form-item label="观察到的症状"><el-input v-model="rf.symptomSummary" type="textarea"/></el-form-item></el-form><template #footer><el-button @click="reactionDialog=false">取消</el-button><el-button type="primary" @click="reaction">保存事件</el-button></template></el-dialog></div></template>
<style scoped>.plan-days{display:grid;grid-template-columns:repeat(7,minmax(180px,1fr));gap:12px;overflow:auto}.plan-meal{border-top:1px solid #eef2f0;padding:10px 0}@media(max-width:760px){.plan-days{display:flex;scroll-snap-type:x mandatory}.plan-days>section{min-width:88%;scroll-snap-align:start}}</style>
