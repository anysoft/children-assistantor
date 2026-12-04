<script setup lang="ts">
import { labelOrText, enumLabel } from "@/utils/labels"


import { t as uiText } from '@/utils/language'
import {computed,reactive,ref,watch} from 'vue'
import {useRoute} from 'vue-router'
import {ElMessage,ElMessageBox} from 'element-plus'
import {dailyApi} from '@/api'
import {useChildrenStore} from '@/stores/children'
import type {DailySetting,DailyTaskTemplate} from '@/types'
const route=useRoute(),store=useChildrenStore(),childId=computed(()=>String(route.params.childId))
const canWrite=computed(()=>['CHILD_OWNER','CHILD_ADMIN','GUARDIAN'].includes(store.children.find(c=>c.childId===childId.value)?.memberRole||''))
const items=ref<DailyTaskTemplate[]>([]),dialog=ref(false),saving=ref(false),loading=ref(true),today=ref(''),editing=ref<EntityId>(),days=ref<number[]>([1,2,3,4,5,6,7])
const labels:Record<string,string>={MEAL:'用餐',MILK:'牛奶',WATER:'饮水',FRUIT:'水果',VEGETABLE:'蔬菜',EGG:'鸡蛋',SLEEP:'睡眠',OUTDOOR:'户外',EXERCISE:'运动',SCREEN:'屏幕',ACTIVITY:'总活动',MVPA:'中高强度活动',SUPPLEMENT:'补剂',CUSTOM:'自定义'}
const setting=reactive<DailySetting>({childId:'',dailyCheckinEnabled:true,dailyCheckinReminderEnabled:true,taskAutoGenerateEnabled:true,dailyCheckinRemindTime:'20:00:00',missingDataAlertEnabled:true,timezoneOverride:''})
const empty=()=>({comparisonType:'MIN_TARGET' as 'MIN_TARGET'|'MAX_TARGET'|'BOOLEAN_TARGET',taskType:'MILK',title:'',description:'',targetValue:500,targetUnit:'ml',daysOfWeek:'1,2,3,4,5,6,7',startDate:today.value,endDate:undefined as string|undefined,enabled:true,reminderEnabled:false,reminderTime:'20:00:00',sortOrder:0})
const form=reactive(empty())
let generation=0
async function load(){const run=++generation;loading.value=true;try{await store.load();const [templates,current,date]=await Promise.all([dailyApi.templates(childId.value),dailyApi.setting(childId.value),dailyApi.today(childId.value)]);if(run!==generation)return;items.value=templates;Object.assign(setting,{timezoneOverride:'',timezone:undefined},current);today.value=date.recordDate}finally{if(run===generation)loading.value=false}}
function edit(item?:DailyTaskTemplate){editing.value=item?.id;Object.assign(form,empty(),item||{});days.value=item?item.daysOfWeek.split(',').map(Number):[1,2,3,4,5,6,7];dialog.value=true}
async function saveTask(){if(!form.title.trim()||!days.value.length||!form.startDate){ElMessage.warning('请填写名称、开始日期并选择执行星期');return}saving.value=true;try{const data={...form,daysOfWeek:[...days.value].sort().join(','),endDate:form.endDate||null};if(editing.value)await dailyApi.updateTemplate(childId.value,editing.value,data);else await dailyApi.createTemplate(childId.value,data);dialog.value=false;ElMessage.success('关注事项已保存');await load()}finally{saving.value=false}}
async function remove(item:DailyTaskTemplate){try{await ElMessageBox.confirm('删除模板后不再生成新任务，历史任务保留。','删除关注事项',{type:'warning'})}catch{return}await dailyApi.deleteTemplate(childId.value,item.id);await load()}
async function saveSetting(){saving.value=true;try{Object.assign(setting,{timezoneOverride:'',timezone:undefined},await dailyApi.updateSetting(childId.value,{...setting,timezone:undefined,timezoneOverride:setting.timezoneOverride||undefined}));ElMessage.success('设置已保存')}finally{saving.value=false}}
watch(childId,()=>{dialog.value=false;void load()},{immediate:true})
</script>
<template><div v-loading="loading">
 <div class="title-row"><div><h1 class="page-title">{{ uiText('每日关注事项', 'Daily priorities') }}</h1><p class="page-subtitle">设置家庭的日常任务，模板调整只影响之后生成的任务。</p></div><el-button v-if="canWrite" :disabled="loading" type="primary" @click="edit()">添加任务</el-button></div>
 <section class="soft-card daily-card"><h3>{{ uiText('记录与提醒', 'Logging and reminders') }}</h3><el-form :disabled="!canWrite||loading||saving" label-position="top"><div class="form-grid">
 <el-form-item label="启用每日记录"><el-switch v-model="setting.dailyCheckinEnabled"/></el-form-item><el-form-item label="未记录时提醒"><el-switch v-model="setting.dailyCheckinReminderEnabled"/></el-form-item>
 <el-form-item label="综合缺失提醒"><el-switch v-model="setting.missingDataAlertEnabled"/></el-form-item><el-form-item label="自动生成任务"><el-switch v-model="setting.taskAutoGenerateEnabled"/></el-form-item>
 <el-form-item label="儿童当地提醒时间"><el-time-picker v-model="setting.dailyCheckinRemindTime" value-format="HH:mm:ss" format="HH:mm" :clearable="false"/></el-form-item>
 <el-form-item label="时区覆盖（留空跟随儿童资料）"><el-input v-model="setting.timezoneOverride" placeholder="如 Asia/Shanghai，可留空"/></el-form-item></div><el-button v-if="canWrite" :loading="saving" type="primary" @click="saveSetting">保存设置</el-button></el-form></section>
 <div class="member-grid"><div v-for="item in items" :key="item.id" class="soft-card"><el-tag>{{labels[item.taskType]||'关联任务'}}</el-tag> <el-tag :type="item.enabled?'success':'info'">{{item.enabled?'已启用':'已停用'}}</el-tag><h3>{{item.title}}</h3><p>{{item.description}}</p><p class="muted">目标 {{item.targetValue??'完成'}} {{labelOrText(item.targetUnit)}} · {{item.daysOfWeek==='1,2,3,4,5,6,7'?'每天':'周 '+item.daysOfWeek}}</p><p class="muted">{{item.startDate}} 起{{item.endDate?'，至 '+item.endDate:''}}<span v-if="item.reminderEnabled"> · {{item.reminderTime?.slice(0,5)}} 提醒</span></p><template v-if="canWrite"><el-button @click="edit(item)">{{ uiText('编辑', 'Edit') }}</el-button><el-button type="danger" plain @click="remove(item)">{{ uiText('删除', 'Delete') }}</el-button></template></div></div>
 <el-empty v-if="!items.length" description="还没有每日关注事项"/>
 <el-dialog v-model="dialog" :title="editing?'编辑关注事项':'添加关注事项'" width="min(560px,94vw)"><el-form label-position="top">
 <el-form-item :label="uiText('类型', 'Type')"><el-select v-model="form.taskType" @change="v=>form.comparisonType=v==='SCREEN'?'MAX_TARGET':'MIN_TARGET'"><el-option v-for="(label,value) in labels" :key="value" :value="value" :label="label"/></el-select></el-form-item>
 <el-form-item label="达标方式"><el-select v-model="form.comparisonType" :disabled="form.taskType==='SCREEN'"><el-option value="MIN_TARGET" label="至少达到目标"/><el-option value="MAX_TARGET" label="不超过上限"/><el-option value="BOOLEAN_TARGET" label="是否完成"/></el-select></el-form-item><el-form-item :label="uiText('名称', 'Name')"><el-input v-model="form.title" :maxlength="120"/></el-form-item><el-form-item label="说明"><el-input v-model="form.description" type="textarea" :maxlength="500"/></el-form-item>
 <div class="form-grid"><el-form-item label="目标"><el-input-number v-model="form.targetValue" :min="0" :max="100000"/></el-form-item><el-form-item label="单位"><el-input v-model="form.targetUnit" placeholder="ml / min / 次" :maxlength="30"/></el-form-item></div>
 <el-form-item label="执行星期"><el-checkbox-group v-model="days"><el-checkbox v-for="(label,index) in ['一','二','三','四','五','六','日']" :key="index" :value="index+1">{{label}}</el-checkbox></el-checkbox-group></el-form-item>
 <div class="form-grid"><el-form-item :label="uiText('开始日期', 'Start date')"><el-date-picker v-model="form.startDate" value-format="YYYY-MM-DD"/></el-form-item><el-form-item label="结束日期（可选）"><el-date-picker v-model="form.endDate" value-format="YYYY-MM-DD"/></el-form-item>
 <el-form-item label="启用"><el-switch v-model="form.enabled"/></el-form-item><el-form-item label="任务提醒"><el-switch v-model="form.reminderEnabled"/></el-form-item><el-form-item v-if="form.reminderEnabled" label="提醒时间"><el-time-picker v-model="form.reminderTime" value-format="HH:mm:ss" format="HH:mm"/></el-form-item><el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" :max="10000"/></el-form-item></div>
 <p class="muted">下限任务达到目标后完成；屏幕任务不超过上限即达标，未记录不会视为零。用餐、自定义与补剂由家庭确认。提醒合并发送，避免打扰。</p>
 </el-form><template #footer><el-button @click="dialog=false">{{ uiText('取消', 'Cancel') }}</el-button><el-button type="primary" :loading="saving" @click="saveTask">{{ uiText('保存', 'Save') }}</el-button></template></el-dialog>
 </div></template>
