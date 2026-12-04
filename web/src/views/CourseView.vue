<script setup lang="ts">
import{computed,onMounted,reactive,ref,watch}from'vue';import{useRoute}from'vue-router';import{ElMessage}from'element-plus';import{courseApi,dailyApi}from'@/api';import{api}from'@/api/http';import{useChildrenStore}from'@/stores/children';import type{Course,CourseSchedule}from'@/types';
const route=useRoute(),courses=ref<Course[]>([]),week=ref<CourseSchedule[]>([]),dialog=ref(false),saving=ref(false),editing=ref<Course|null>(null);const childId=computed(()=>String(route.params.childId));const days=['周一','周二','周三','周四','周五','周六','周日'];const today=new Date().toISOString().slice(0,10);const form=reactive({courseName:'',courseType:'SCHOOL',teacherName:'',location:'',remark:'',status:'ACTIVE',dayOfWeek:1,startTime:'08:30',endTime:'09:10',validFrom:today,validTo:'',isLastClassOfDay:false,pickupRequired:false,sortOrder:0});
const childrenStore=useChildrenStore(),canManage=computed(()=>['CHILD_OWNER','CHILD_ADMIN'].includes(childrenStore.children.find(item=>item.childId===childId.value)?.memberRole||''));
const canRecordActivity=computed(()=>['CHILD_OWNER','CHILD_ADMIN','GUARDIAN'].includes(childrenStore.children.find(item=>item.childId===childId.value)?.memberRole||''))
const activityDialog=ref(false),activitySaving=ref(false),selectedSchedule=ref<CourseSchedule|null>(null),activityTypes=ref<{id:EntityId;activityCode:string;nameCn:string}[]>([])
const actual=reactive({activityTypeId:'',activityDate:'',durationMinutes:40,intensityLevel:'UNKNOWN',isOutdoor:false,remark:'',confirmed:false})
async function recordAsActivity(item:CourseSchedule){
 const requestedChild=childId.value
 const [types,current]=await Promise.all([api<{id:EntityId;activityCode:string;nameCn:string}[]>({url:`/api/v1/children/${requestedChild}/activity-types`}),dailyApi.today(requestedChild)])
 if(requestedChild!==childId.value)return
 activityTypes.value=types;selectedSchedule.value=item
 const d=new Date(current.recordDate+'T00:00:00Z'),weekday=d.getUTCDay()||7;d.setUTCDate(d.getUTCDate()-(weekday-item.dayOfWeek+7)%7)
 const minutes=(v:string)=>Number(v.slice(0,2))*60+Number(v.slice(3,5))
 Object.assign(actual,{activityTypeId:types.find(t=>t.activityCode==='PE_CLASS')?.id??'',activityDate:d.toISOString().slice(0,10),
 durationMinutes:Math.max(1,minutes(item.endTime)-minutes(item.startTime)),intensityLevel:'UNKNOWN',isOutdoor:false,remark:'',confirmed:false})
 activityDialog.value=true
}
async function saveActivity(){
 if(!selectedSchedule.value||!actual.confirmed||!actual.activityTypeId){ElMessage.warning('请选择活动类型并确认实际参与');return}
 const requestedChild=childId.value,selected=selectedSchedule.value;activitySaving.value=true
 try{await api({url:`/api/v1/children/${requestedChild}/schedules/${selected.id}/record-as-activity`,method:'POST',
 data:{actualParticipationConfirmed:actual.confirmed,activity:{activityTypeId:actual.activityTypeId,activityDate:actual.activityDate,durationMinutes:actual.durationMinutes,
 intensityLevel:actual.intensityLevel,isOutdoor:actual.isOutdoor,remark:actual.remark}}})
 if(requestedChild===childId.value){activityDialog.value=false;ElMessage.success('实际活动已记录，日汇总与任务已更新')}
 }finally{activitySaving.value=false}
}
watch(childId,()=>{activityDialog.value=false;selectedSchedule.value=null})
const byDay=(day:number)=>week.value.filter(item=>item.dayOfWeek===day).sort((a,b)=>a.startTime.localeCompare(b.startTime));
async function load(){if(!childId.value)return;[courses.value,week.value]=await Promise.all([courseApi.list(childId.value),courseApi.week(childId.value)])}
function reset(){editing.value=null;Object.assign(form,{courseName:'',courseType:'SCHOOL',teacherName:'',location:'',remark:'',status:'ACTIVE',dayOfWeek:1,startTime:'08:30',endTime:'09:10',validFrom:today,validTo:'',isLastClassOfDay:false,pickupRequired:false,sortOrder:0});dialog.value=true}function edit(course:Course){editing.value=course;Object.assign(form,course);dialog.value=true}
async function save(){saving.value=true;try{if(editing.value)await courseApi.update(editing.value.id,form);else{const course=await courseApi.create(childId.value,form);await courseApi.schedule(course.id,{dayOfWeek:form.dayOfWeek,startTime:form.startTime,endTime:form.endTime,validFrom:form.validFrom,validTo:form.validTo||null,isLastClassOfDay:form.isLastClassOfDay,pickupRequired:form.pickupRequired,sortOrder:form.sortOrder,status:'ACTIVE'})}dialog.value=false;ElMessage.success(editing.value?'课程已更新':'课程和周安排已创建');await load()}finally{saving.value=false}}
onMounted(load);watch(childId,load)
</script>
<template><div><div class="title-row"><div><h1 class="page-title">一周课程表</h1><p class="page-subtitle">按周查看学校、培训与兴趣课程。</p></div><el-button v-if="canManage" type="primary" @click="reset">添加课程</el-button></div><div class="schedule"><section v-for="(name,index) in days" :key="name" class="day-column"><div class="day-title">{{name}}</div><article v-for="item in byDay(index+1)" :key="item.id" class="course-card" :class="item.courseType.toLowerCase()"><b>{{item.courseName}}</b><small>{{item.startTime.slice(0,5)}}–{{item.endTime.slice(0,5)}}</small><el-tag v-if="item.lastClassOfDay" size="small" type="success">放学</el-tag><el-button v-if="canRecordActivity" size="small" link type="primary" @click="recordAsActivity(item)">记录为实际活动</el-button></article><p v-if="!byDay(index+1).length" class="empty-day">暂无课程</p></section></div><div class="soft-card" style="margin-top:20px"><h3>课程列表</h3><el-table :data="courses"><el-table-column prop="courseName" label="课程"/><el-table-column prop="courseType" label="类型"/><el-table-column prop="teacherName" label="老师"/><el-table-column prop="location" label="地点"/><el-table-column v-if="canManage" label="操作" width="90"><template #default="scope"><el-button link type="primary" @click="edit(scope.row)">编辑</el-button></template></el-table-column></el-table></div><el-dialog v-model="dialog" :title="editing?'编辑课程':'添加课程与周安排'" width="min(680px,94vw)"><el-form label-position="top" :model="form"><div class="form-grid"><el-form-item label="课程名称"><el-input v-model="form.courseName"/></el-form-item><el-form-item label="课程类型"><el-select v-model="form.courseType"><el-option label="学校课程" value="SCHOOL"/><el-option label="培训" value="TRAINING"/><el-option label="兴趣" value="INTEREST"/><el-option label="其他" value="OTHER"/></el-select></el-form-item><el-form-item label="老师"><el-input v-model="form.teacherName"/></el-form-item><el-form-item label="地点"><el-input v-model="form.location"/></el-form-item><template v-if="!editing"><el-form-item label="星期"><el-select v-model="form.dayOfWeek"><el-option v-for="(day,index) in days" :key="day" :label="day" :value="index+1"/></el-select></el-form-item><el-form-item label="有效日期"><el-date-picker v-model="form.validFrom" type="date" value-format="YYYY-MM-DD"/></el-form-item><el-form-item label="开始时间"><el-time-picker v-model="form.startTime" value-format="HH:mm:ss" format="HH:mm"/></el-form-item><el-form-item label="结束时间"><el-time-picker v-model="form.endTime" value-format="HH:mm:ss" format="HH:mm"/></el-form-item><el-form-item><el-checkbox v-model="form.isLastClassOfDay">当天最后一节（结束后视为放学）</el-checkbox></el-form-item><el-form-item><el-checkbox v-model="form.pickupRequired">需要接送</el-checkbox></el-form-item></template></div></el-form><template #footer><el-button @click="dialog=false">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存</el-button></template></el-dialog>
<el-dialog v-model="activityDialog" title="记录为实际活动" width="min(540px,94vw)">
 <el-alert title="课表只是计划，不计入已完成运动。请确认实际参与日期、时长和强度。" type="info" :closable="false"/>
 <el-form label-position="top" :disabled="activitySaving">
  <el-form-item label="活动类型"><el-select v-model="actual.activityTypeId"><el-option v-for="item in activityTypes" :key="item.id" :value="item.id" :label="item.nameCn"/></el-select></el-form-item>
  <el-form-item label="实际日期"><el-date-picker v-model="actual.activityDate" value-format="YYYY-MM-DD"/></el-form-item>
  <el-form-item label="实际参与分钟"><el-input-number v-model="actual.durationMinutes" :min="1" :max="1440"/></el-form-item>
  <el-form-item label="实际强度"><el-select v-model="actual.intensityLevel"><el-option value="UNKNOWN" label="不确定"/><el-option value="LIGHT" label="轻度"/><el-option value="MODERATE" label="中等"/><el-option value="VIGOROUS" label="较高强度"/></el-select></el-form-item>
  <el-form-item label="户外"><el-switch v-model="actual.isOutdoor"/></el-form-item>
  <el-form-item label="备注"><el-input v-model="actual.remark" maxlength="2000"/></el-form-item>
  <el-checkbox v-model="actual.confirmed">我确认孩子实际参与了上述活动</el-checkbox>
 </el-form>
 <template #footer><el-button @click="activityDialog=false">取消</el-button><el-button type="primary" :disabled="!actual.confirmed" :loading="activitySaving" @click="saveActivity">保存实际活动</el-button></template>
</el-dialog></div></template>
