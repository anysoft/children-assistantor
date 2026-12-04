<script setup lang="ts">
import {ref,watch} from 'vue'
import {ElMessage,ElMessageBox} from 'element-plus'
import client,{api} from '@/api/http'
const props=defineProps<{childId:string;ownerId:string;ownerType:string}>()
const rows=ref<{id:string;originalName:string;byteSize:number}[]>([]),busy=ref(false),error=ref('');let generation=0
async function load(){const run=++generation;rows.value=[];error.value='';try{const data=await api<typeof rows.value>({url:`/api/v1/children/${props.childId}/health-attachments`,params:{ownerType:props.ownerType,ownerId:props.ownerId}});if(run===generation)rows.value=data}catch{if(run===generation)error.value='附件加载失败，请检查权限后重试'}}
async function upload(event:Event){const input=event.target as HTMLInputElement,file=input.files?.[0];if(!file)return;if(file.size>10*1024*1024){ElMessage.warning('文件不能超过 10 MB');input.value='';return}busy.value=true;const data=new FormData();data.append('file',file)
 try{await api({url:`/api/v1/children/${props.childId}/health-attachments`,method:'POST',params:{ownerType:props.ownerType,ownerId:props.ownerId},data});await load()}catch(e:any){ElMessage.error(e.response?.data?.message||'上传失败')}finally{busy.value=false;input.value=''}}
async function download(row:typeof rows.value[number]){try{const response=await client.get(`/api/v1/health-attachments/${row.id}/download`,{responseType:'blob'});const url=URL.createObjectURL(response.data);const a=document.createElement('a');a.href=url;a.download=row.originalName;a.click();setTimeout(()=>URL.revokeObjectURL(url),1000)}catch{ElMessage.error('无权下载或文件不可用')}}
async function remove(id:string){try{await ElMessageBox.confirm('删除附件后将不能再下载，文件按服务器保留策略处理。','删除附件',{confirmButtonText:'删除',cancelButtonText:'取消'})}catch{return}try{await api({url:`/api/v1/health-attachments/${id}`,method:'DELETE'});await load()}catch{ElMessage.error('附件删除失败')}}
watch(()=>[props.childId,props.ownerId,props.ownerType],load,{immediate:true})
</script>
<template><section><h3>报告附件</h3><p>PDF、PNG、JPEG，单文件最多 10 MB。仅授权家庭成员可下载。</p><label>选择报告文件<input type="file" accept="application/pdf,image/png,image/jpeg" :disabled="busy" @change="upload"/></label><el-alert v-if="error" :title="error" type="error"/><ul><li v-for="row in rows" :key="row.id"><el-button link type="primary" @click="download(row)">{{row.originalName}}</el-button> <span>{{Math.ceil(row.byteSize/1024)}} KB</span><el-button link type="danger" @click="remove(row.id)">删除</el-button></li></ul></section></template>
<style scoped>section{margin-top:1rem;border-top:1px solid #dce2e8;padding-top:1rem}label{display:grid;gap:.6rem}li{padding:.5rem 0}p{line-height:1.6}</style>
