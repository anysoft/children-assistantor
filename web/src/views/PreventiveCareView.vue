<script setup lang="ts">
import { optionLabel, enumLabel } from "@/utils/labels"


import { t as uiText } from '@/utils/language'
import PreventiveSummaryCards from '@/components/PreventiveSummaryCards.vue'
import {computed,reactive,ref,watch} from 'vue'
import {useRoute} from 'vue-router'
import {ElMessage,ElMessageBox} from 'element-plus'
import {api} from '@/api/http'
import {useChildrenStore} from '@/stores/children'
import PreventiveVisionChart from '@/components/PreventiveVisionChart.vue'
import PreventiveRecordExtras from '@/components/PreventiveRecordExtras.vue'
import HealthAttachmentPanel from '@/components/HealthAttachmentPanel.vue'
import PhysicalExamDetail from '@/components/PhysicalExamDetail.vue'
const ownerTypes:Record<string,string>={'vaccinations':'VACCINATION','vision-exams':'VISION_EXAM','glasses-prescriptions':'GLASSES_PRESCRIPTION','dental-visits':'DENTAL_VISIT','tooth-events':'TOOTH_EVENT','physical-exams':'PHYSICAL_EXAM'}
type Row=Record<string,any>
type Field={key:string;label:string;type?:string;options?:[string,string][];required?:boolean}
const route=useRoute(),children=useChildrenStore(),childId=computed(()=>String(route.params.childId))
const allowed=computed(()=>['CHILD_OWNER','CHILD_ADMIN','GUARDIAN'].includes(children.children.find(c=>String(c.childId)===childId.value)?.memberRole||''))
const loading=ref(false),saving=ref(false),error=ref(''),tab=ref('vaccinations'),rows=ref<Row[]>([]),definitions=ref<Row[]>([]),standards=ref<Row[]>([]),schedule=ref<Row|null>(null),chart=ref<Row|null>(null)
const editing=ref<string>(),dialog=ref(false),form=reactive<Row>({}),setting=reactive({scheduleStandardId:'',reminderEnabled:false,remindDaysBefore:7})
const from=ref('2020-01-01'),to=ref(new Date().toLocaleDateString('en-CA'))
const page=ref(1),total=ref(0),revision=ref(0)
let dateChildId=''
const toothEvents:Record<string,string>={ERUPTED:'萌出',LOST:'脱落',CARIES_RECORDED:'记录龋齿',FILLED:'补牙',SEALED:'窝沟封闭',FLUORIDE:'涂氟',EXTRACTED:'拔除',TRAUMA:'外伤',OTHER:'其他事件'}
function toothState(code:string){const latest=[...(chart.value?.events||[])].filter(e=>e.toothCode===code).sort((a,b)=>b.eventDate.localeCompare(a.eventDate)||String(b.id).localeCompare(String(a.id)))[0];return latest?optionLabel(latest.eventType, toothEvents[latest.eventType] || enumLabel(latest.eventType)):'未记录'}
const modules=[['vaccinations','疫苗'],['vision-exams','视力检查'],['axial-lengths','眼轴'],['glasses-prescriptions','眼镜处方'],['dental-visits','牙科就诊'],['tooth-events','牙齿事件'],['physical-exams','体检']]
const sources:[string,string][]=[['PARENT_REPORTED','家长记录'],['DOCTOR','医生'],['HOSPITAL','医院'],['SCHOOL','学校'],['COMMUNITY','社区'],['IMPORTED','导入记录']]
const common:Field[]=[{key:'recordSource',label:'记录来源',options:sources,required:true},{key:'remark',label:'备注'}]
const fields=computed<Field[]>(()=>{
 const date=(key:string,label:string):Field=>({key,label,type:'date',required:true})
 const number=(key:string,label:string):Field=>({key,label,type:'number'})
 const institution={key:'institutionName',label:'机构'}
 if(tab.value==='vaccinations')return [{key:'vaccineId',label:'疫苗',options:definitions.value.map(d=>[String(d.id),d.nameCn]),required:true},date('vaccinatedAt','接种日期'),number('doseNumber','第几剂'),institution,{key:'batchNumber',label:'批次'},...common]
 if(tab.value==='vision-exams')return [date('examDate','检查日期'),{key:'examType',label:'检查类型',options:[['SCHOOL_SCREENING','学校筛查'],['HOSPITAL','医院'],['CLINIC','诊所'],['PHYSICAL_EXAM','体检'],['OTHER','其他']],required:true},{key:'acuityScale',label:'视力标度',options:[['DECIMAL','小数视力'],['LOGMAR','LogMAR'],['FIVE_POINT','五分记录法']],required:true},institution,number('uncorrectedVisualAcuityRight','右眼裸眼视力'),number('uncorrectedVisualAcuityLeft','左眼裸眼视力'),number('correctedVisualAcuityRight','右眼矫正视力'),number('correctedVisualAcuityLeft','左眼矫正视力'),{key:'nextFollowupDate',label:'医生指定复查日期',type:'date'},...common]
 if(tab.value==='axial-lengths')return [date('measuredAt','测量日期'),number('rightEyeMm','右眼眼轴（mm）'),number('leftEyeMm','左眼眼轴（mm）'),{key:'deviceName',label:'设备名称'},institution,...common]
 if(tab.value==='glasses-prescriptions')return [date('prescribedAt','处方日期'),number('rightSphere','右眼球镜（D）'),number('rightCylinder','右眼柱镜（D）'),number('rightAxis','右眼轴位（°）'),number('leftSphere','左眼球镜（D）'),number('leftCylinder','左眼柱镜（D）'),number('leftAxis','左眼轴位（°）'),number('pdMm','瞳距（mm）'),institution,...common]
 if(tab.value==='dental-visits')return [date('visitDate','就诊日期'),{key:'visitType',label:'就诊类型',options:[['ROUTINE_CHECK','常规检查'],['FLUORIDE','涂氟'],['SEALANT','窝沟封闭'],['CARIES_TREATMENT','龋齿治疗'],['ORTHODONTIC','正畸'],['TOOTH_EXTRACTION','拔牙'],['OTHER','其他']],required:true},institution,{key:'dentistName',label:'牙医'},{key:'summary',label:'检查记录'},{key:'recommendation',label:'医生建议'},{key:'nextFollowupDate',label:'医生指定复查日期',type:'date'},{key:'recordSource',label:'记录来源',options:sources,required:true}]
 if(tab.value==='tooth-events')return [date('eventDate','事件日期'),{key:'toothCode',label:'牙位',options:(chart.value?.definitions||[]).map((d:Row)=>[d.toothCode,d.nameCn]),required:true},{key:'eventType',label:'事件',options:[['ERUPTED','萌出'],['LOST','脱落'],['CARIES_RECORDED','明确记录龋齿'],['FILLED','补牙'],['SEALED','窝沟封闭'],['FLUORIDE','涂氟'],['EXTRACTED','拔除'],['TRAUMA','外伤'],['OTHER','其他']],required:true},{key:'detail',label:'记录详情'},{key:'recordSource',label:'记录来源',options:sources,required:true}]
 return [date('examDate','体检日期'),{key:'examType',label:'体检类型',options:[['CHILD_HEALTH_CHECK','儿童保健'],['SCHOOL_PHYSICAL','学校体检'],['HOSPITAL_PHYSICAL','医院体检'],['COMMUNITY_SCREENING','社区筛查'],['OTHER','其他']],required:true},institution,{key:'doctorName',label:'医生'},{key:'overallResult',label:'原报告结果'},{key:'recommendation',label:'医生建议'},{key:'nextExamDate',label:'指定下次体检日期',type:'date'},{key:'recordSource',label:'记录来源',options:sources,required:true}]
})
let generation=0
const statusLabels:Row={UPCOMING:'即将到期',DUE:'待接种',OVERDUE:'超过计划窗口',COMPLETED:'已记录接种',UNKNOWN:'信息不足',NOT_APPLICABLE:'明确不适用'}
const title=computed(()=>modules.find(m=>m[0]===tab.value)?.[1]||'儿童保健')
const dateOf=(r:Row)=>r.vaccinatedAt||r.examDate||r.measuredAt||r.prescribedAt||r.visitDate||r.eventDate
async function load(){const run=++generation,id=childId.value;loading.value=true;error.value='';rows.value=[];schedule.value=null;chart.value=null
 try{await children.load();if(!allowed.value)throw new Error('当前成员角色不能访问儿童保健记录')
 if(dateChildId!==id){const profile=await api<Row>({url:`/api/v1/children/${id}`});if(run!==generation)return;to.value=new Intl.DateTimeFormat('en-CA',{timeZone:profile.timezone||'Asia/Shanghai'}).format(new Date());const earliest=new Date(to.value+'T12:00:00Z');earliest.setUTCFullYear(earliest.getUTCFullYear()-10);from.value=profile.birthday<earliest.toISOString().slice(0,10)?earliest.toISOString().slice(0,10):profile.birthday;dateChildId=id}
 const data=await api<any>({url:`/api/v1/children/${id}/${tab.value}`,params:{from:from.value,to:to.value,page:page.value,size:100}})
 if(run!==generation)return;rows.value=(Array.isArray(data)?data:data.records).map((r:Row)=>r.exam?{...r.exam,refractions:r.refractions}:r);total.value=data.total||0;revision.value++
 if(tab.value==='vaccinations'){const [d,s,p,c]=await Promise.all([api<Row[]>({url:`/api/v1/children/${id}/vaccine-definitions`}),api<Row[]>({url:`/api/v1/children/${id}/vaccination-standards`}),api<Row|null>({url:`/api/v1/children/${id}/vaccination-schedule`}),api<Row|null>({url:`/api/v1/children/${id}/vaccination-setting`})]);if(run!==generation)return;definitions.value=d;standards.value=s;schedule.value=p;Object.assign(setting,c||{scheduleStandardId:'',reminderEnabled:false,remindDaysBefore:7})}
 if(tab.value==='tooth-events'){const c=await api<Row>({url:`/api/v1/children/${id}/dental-chart`});if(run===generation)chart.value=c}
 }catch(e:any){if(run===generation)error.value=e.response?.data?.message||e.message||'加载失败，请重试'}finally{if(run===generation)loading.value=false}}
function edit(row?:Row){for(const key of Object.keys(form))delete form[key];Object.assign(form,row||{recordSource:'PARENT_REPORTED',refractions:[]});editing.value=row?String(row.id):undefined;dialog.value=true}
function recordDose(item:Row){edit();Object.assign(form,{vaccineId:String(item.vaccineId),doseNumber:item.doseNumber,scheduleEntryId:item.entryId,vaccinatedAt:to.value})}
async function save(){if(saving.value)return;for(const f of fields.value)if(f.required&&(form[f.key]==null||form[f.key]==='')){ElMessage.warning(`请填写${f.label}`);return}
 const id=childId.value,resource=tab.value;saving.value=true
 try{const payload:Row={...form};for(const f of fields.value)if(payload[f.key]==='')payload[f.key]=null
 if(resource==='vision-exams')payload.refractions??=[]
 await api({url:editing.value?`/api/v1/${resource}/${editing.value}`:`/api/v1/children/${id}/${resource}`,method:editing.value?'PUT':'POST',data:payload});if(id===childId.value){dialog.value=false;ElMessage.success('记录已保存');await load()}}
 catch(e:any){ElMessage.error(e.response?.data?.message||'保存失败，请检查填写内容')}finally{saving.value=false}}
async function remove(row:Row){try{await ElMessageBox.confirm('删除这条记录？关联专业记录不会被一并删除。','确认删除',{type:'warning',confirmButtonText:'删除',cancelButtonText:'取消'})}catch{return}
 const id=childId.value,resource=tab.value;try{await api({url:`/api/v1/${resource}/${row.id}`,method:'DELETE'});if(id===childId.value)await load()}catch{ElMessage.error('删除失败')}}
async function saveSetting(){try{await api({url:`/api/v1/children/${childId.value}/vaccination-setting`,method:'PUT',data:setting});await load();ElMessage.success('计划版本已选择')}catch(e:any){ElMessage.error(e.response?.data?.message||'设置失败')}}
watch([childId,tab],()=>{dialog.value=false;page.value=1;load()},{immediate:true})
</script>
<template><section class="preventive"><div class="heading"><div><h1>{{ uiText('儿童保健', 'Preventive care') }}</h1><p>记录接种、检查和医生建议；未记录不代表正常。</p></div><el-button v-if="allowed" type="primary" :disabled="loading" @click="edit()">记录{{title}}</el-button></div>
 <el-alert v-if="error" :title="error" type="error" show-icon :closable="false"/>
 <el-tabs v-model="tab"><el-tab-pane v-for="m in modules" :key="m[0]" :name="m[0]" :label="m[1]"/></el-tabs>
 <div v-if="allowed" v-loading="loading"><PreventiveSummaryCards :child-id="childId" :revision="revision"/>
 <div v-if="tab!=='vaccinations'" class="filters"><label>{{ uiText('开始日期', 'Start date') }}<el-date-picker v-model="from" value-format="YYYY-MM-DD"/></label><label>{{ uiText('结束日期', 'End date') }}<el-date-picker v-model="to" value-format="YYYY-MM-DD"/></label><el-button @click="load">{{ uiText('查询', 'Search') }}</el-button></div>
 <section v-if="tab==='vaccinations'" class="panel"><h2>{{ uiText('接种计划', 'Vaccination plan') }}</h2><el-empty v-if="!standards.length" description="尚未装载经核验的接种标准，请管理员导入有来源的计划。"/>
 <template v-else><el-select v-model="setting.scheduleStandardId" placeholder="家庭明确选择地区及版本"><el-option v-for="s in standards" :key="s.id" :value="s.id" :label="`${s.standardName} · ${s.countryCode}/${s.regionCode||'全国'} · ${s.version}`"/></el-select><el-button @click="saveSetting">选择计划</el-button><div><el-checkbox v-model="setting.reminderEnabled">启用计划提醒</el-checkbox><label>提前天数 <el-input-number v-model="setting.remindDaysBefore" :min="0" :max="365"/></label><el-button @click="saveSetting">保存提醒设置</el-button></div></template>
 <p v-if="schedule">来源：<a :href="schedule.standard.sourceUrl" target="_blank" rel="noopener noreferrer">{{schedule.standard.sourceName}}</a> · {{schedule.standard.version}}</p>
 <ul v-if="schedule"><li v-for="item in schedule.items" :key="item.entryId">{{definitions.find(d=>String(d.id)===String(item.vaccineId))?.nameCn}} 第{{item.doseNumber}}剂 · {{statusLabels[item.status]}} <span>{{item.dueFrom||''}} {{item.dueThrough?`至 ${item.dueThrough}`:''}}</span> <el-button v-if="item.status!=='COMPLETED'" size="small" @click="recordDose(item)">记录本剂</el-button></li></ul>
 </section>
 <section v-if="chart" class="panel"><h2>{{ uiText('牙位记录', 'Tooth records') }}</h2><p>牙位以儿童自身左右为准。点击牙位查看已有事件；空白表示未记录。</p><div v-for="kind in ['PRIMARY','PERMANENT']" :key="kind"><h3>{{kind==='PRIMARY'?'乳牙':'恒牙'}}</h3><div class="teeth"><button v-for="tooth in chart.definitions.filter((d:Row)=>d.dentitionType===kind)" :key="tooth.toothCode" :title="tooth.nameCn" @click="ElMessage.info(chart.events.filter((e:Row)=>e.toothCode===tooth.toothCode).map((e:Row)=>`${e.eventDate} ${optionLabel(e.eventType, toothEvents[e.eventType] || enumLabel(e.eventType))}`).join('；')||'尚未记录')">{{tooth.toothCode}}<small>{{toothState(tooth.toothCode)}}</small></button></div></div></section>
 <section v-if="rows.length&&(tab==='vision-exams'||tab==='axial-lengths')" class="panel"><h2>{{ uiText('测量趋势', 'Measurement trends') }}</h2><p>不同标度、方法或设备的数据不可直接比较；图表不提供诊断。</p><PreventiveVisionChart :rows="rows" :kind="tab==='axial-lengths'?'axial':'acuity'"/><PreventiveVisionChart v-if="tab==='vision-exams'&&rows.some(r=>r.refractions?.length)" :rows="rows" kind="se"/></section>
 <section class="panel"><h2>{{title}}历史</h2><el-empty v-if="!rows.length" description="此范围内尚无记录"/><article v-for="row in rows" :key="row.id" class="history"><div><strong>{{dateOf(row)}}</strong><p>{{row.institutionName||'未填写机构'}}<span v-if="row.toothCode"> · 牙位 {{row.toothCode}}</span></p><p v-if="row.uncorrectedVisualAcuityRight!=null||row.uncorrectedVisualAcuityLeft!=null">裸眼：右 {{row.uncorrectedVisualAcuityRight??'未记录'}} / 左 {{row.uncorrectedVisualAcuityLeft??'未记录'}} · {{enumLabel(row.acuityScale)}}</p><p v-if="row.rightEyeMm!=null||row.leftEyeMm!=null">眼轴：右 {{row.rightEyeMm??'未记录'}} / 左 {{row.leftEyeMm??'未记录'}} mm</p><p v-for="r in row.refractions||[]" :key="r.id">{{r.eye==='RIGHT'?'右眼':'左眼'}} SE {{r.sphericalEquivalent??'信息不足'}} D · {{r.measurementMethod}} · 散瞳 {{enumLabel(r.cycloplegic)}}</p></div><div><el-button @click="edit(row)">{{ uiText('编辑', 'Edit') }}</el-button><el-button type="danger" plain @click="remove(row)">{{ uiText('删除', 'Delete') }}</el-button></div></article><el-pagination v-if="tab==='vaccinations'&&total>100" v-model:current-page="page" :total="total" :page-size="100" layout="prev,pager,next,total" @current-change="load"/></section>
 </div>
 <el-dialog v-model="dialog" :title="`${editing?'编辑':'新增'}${title}`" width="min(640px,94vw)" :close-on-click-modal="false"><el-form label-position="top"><div class="form-grid"><el-form-item v-for="f in fields" :key="f.key" :label="f.label" :required="f.required"><el-select v-if="f.options" v-model="form[f.key]" clearable><el-option v-for="o in f.options" :key="o[0]" :label="optionLabel(o[0], o[1])" :value="o[0]"/></el-select><el-date-picker v-else-if="f.type==='date'" v-model="form[f.key]" value-format="YYYY-MM-DD"/><el-input-number v-else-if="f.type==='number'" v-model="form[f.key]" :controls="false"/><el-input v-else v-model="form[f.key]" maxlength="2000"/></el-form-item></div><PreventiveRecordExtras :resource="tab" :form="form" :editing="!!editing"/></el-form><PhysicalExamDetail v-if="editing&&tab==='physical-exams'" :child-id="childId" :exam-id="editing"/><HealthAttachmentPanel v-if="editing&&ownerTypes[tab]" :child-id="childId" :owner-id="editing" :owner-type="ownerTypes[tab]!"/><template #footer><el-button :disabled="saving" @click="dialog=false">{{ uiText('取消', 'Cancel') }}</el-button><el-button type="primary" :loading="saving" @click="save">{{ uiText('保存', 'Save') }}</el-button></template></el-dialog>
</section></template>
<style scoped>
.preventive{font-size:1rem}.heading,.history,.filters{display:flex;justify-content:space-between;align-items:center;gap:1rem}.heading p{color:#526174}.filters{justify-content:flex-start;flex-wrap:wrap;margin:1rem 0}.filters label{display:grid;gap:.5rem}.panel{background:var(--el-bg-color,#fff);border:1px solid var(--el-border-color,#dce2e8);border-radius:14px;padding:1.25rem;margin:1rem 0}.panel h2{font-size:1.15rem;margin-top:0}.history{border-top:1px solid #e4e8ed;padding:1rem 0}.history p{margin:.4rem 0}.form-grid{display:grid;grid-template-columns:1fr 1fr;gap:0 1rem}.form-grid :deep(.el-input-number),.form-grid :deep(.el-date-editor){width:100%}.teeth{display:grid;grid-template-columns:repeat(8,minmax(0,1fr));gap:.4rem}.teeth button{padding:.6rem .2rem;background:#f3f7fc;border:1px solid #c8d7e8;border-radius:8px;font-size:1rem;cursor:pointer}.teeth small{display:block;font-size:.75rem}li{padding:.6rem 0}li span{color:#526174}@media(max-width:640px){.heading,.history{align-items:flex-start;flex-direction:column}.form-grid{grid-template-columns:1fr}.teeth{grid-template-columns:repeat(4,minmax(0,1fr))}}
</style>
