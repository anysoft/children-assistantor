<script setup lang="ts">
import { enumLabel } from "@/utils/labels"

import { t as uiText } from '@/utils/language'
import{computed,onMounted,reactive,ref,watch}from'vue';
import{useRoute}from'vue-router';
import{ElMessage,ElMessageBox}from'element-plus';
import{memberApi}from'@/api';
import{useChildrenStore}from'@/stores/children';

import type{ChildMember,ChildRole,Invitation,RelationType}from'@/types';

const route=useRoute(),children=useChildrenStore(),members=ref<ChildMember[]>([]),inviteDialog=ref(false),editDialog=ref(false),step=ref(0),created=ref<Invitation|null>(null),editing=ref<ChildMember|null>(null);
const childId=computed(()=>String(route.params.childId));
const currentRole=computed(()=>children.children.find(item=>item.childId===childId.value)?.memberRole);
const canManage=computed(()=>['CHILD_OWNER','CHILD_ADMIN'].includes(currentRole.value||''));
const isOwner=computed(()=>currentRole.value==='CHILD_OWNER');
const inviteForm=reactive<{invitee:string;relationType:RelationType;memberRole:ChildRole;expiresInHours:number}>({invitee:'',relationType:'OTHER',memberRole:'GUARDIAN',expiresInHours:72});
const editForm=reactive<{relationType:RelationType;memberRole:ChildRole;displayName:string;isPrimary:boolean}>({relationType:'OTHER',memberRole:'GUARDIAN',displayName:'',isPrimary:false});
const relations:[RelationType,string][]=[['FATHER','爸爸'],['MOTHER','妈妈'],['GRANDFATHER','爷爷'],['GRANDMOTHER','奶奶'],['MATERNAL_GRANDFATHER','外公'],['MATERNAL_GRANDMOTHER','外婆'],['BROTHER','哥哥/弟弟'],['SISTER','姐姐/妹妹'],['RELATIVE','亲属'],['NANNY','保姆'],['TEACHER','老师'],['OTHER','其他']];
const roles:{value:ChildRole;label:string;description:string}[]=[{value:'CHILD_ADMIN',label:'管理员',description:'管理儿童资料、课程、接送、告警和普通成员'},{value:'GUARDIAN',label:'监护人',description:'查看日常数据、记录照护信息并确认接送'},{value:'VIEWER',label:'查看者',description:'只读查看基础资料、课程和接送'},{value:'PICKUP_ONLY',label:'接送成员',description:'仅查看必要课程与接送信息，并更新接送进度'}];

async function load(){if(childId.value)members.value=await memberApi.list(childId.value)}
function openInvite(){Object.assign(inviteForm,{invitee:'',relationType:'OTHER',memberRole:'GUARDIAN',expiresInHours:72});step.value=0;created.value=null;inviteDialog.value=true}
function next(){if(step.value===2)return invite();step.value++}
async function invite() {
  const invitation = await memberApi.invite(childId.value, inviteForm)
  if (invitation.inviteUrl) {
    const { pathname } = new URL(invitation.inviteUrl, window.location.origin)
    invitation.inviteUrl = /^\/invite\/[A-Za-z0-9_-]+$/.test(pathname)
      ? new URL(pathname, window.location.origin).href
      : undefined
  }
  created.value = invitation
  ElMessage.success('邀请已创建')
}

async function copy() {
  const url = created.value?.inviteUrl
  if (!url) return
  try {
    await navigator.clipboard.writeText(url)
    ElMessage.success('邀请链接已复制')
  } catch {
    ElMessage.info('当前浏览器无法自动复制，请选中邀请链接手动复制')
  }
}
function canEdit(member:ChildMember){return isOwner.value?member.memberRole!=='CHILD_OWNER':currentRole.value==='CHILD_ADMIN'&&!['CHILD_OWNER','CHILD_ADMIN'].includes(member.memberRole)}
function canTransfer(member:ChildMember){return isOwner.value&&member.memberRole!=='CHILD_OWNER'}
function openEdit(member:ChildMember){editing.value=member;Object.assign(editForm,{relationType:member.relationType,memberRole:member.memberRole,displayName:member.displayName||'',isPrimary:member.primary});editDialog.value=true}
async function saveEdit(){if(!editing.value)return;await memberApi.update(childId.value,editing.value.id,editForm);editDialog.value=false;ElMessage.success('成员信息已更新');await load()}
async function remove(member:ChildMember){await ElMessageBox.confirm(`确认移除 ${member.displayName||member.nickname}？该账号将无法继续访问这个孩子。`,'移除家庭成员',{type:'warning'});await memberApi.remove(childId.value,member.id);ElMessage.success('成员已移除');await load()}
async function transfer(member:ChildMember){await ElMessageBox.confirm(`确认把 Owner 转移给 ${member.displayName||member.nickname}？你将变为儿童管理员。`,'转移 Owner',{type:'warning',confirmButtonText:'确认转移'});await memberApi.transferOwner(childId.value,member.id);ElMessage.success('Owner 已转移');await children.load();await load()}
async function command(value:string){const [action,id]=value.split(':');const member=members.value.find(item=>String(item.id)===id);if(!member)return;if(action==='edit')openEdit(member);if(action==='remove')await remove(member);if(action==='transfer')await transfer(member)}
onMounted(load);watch(childId,load)
</script>

<template><div><div class="title-row"><div><h1 class="page-title">{{ uiText('家庭成员', 'Family members') }}</h1><p class="page-subtitle">共同管理孩子的家庭成员；家庭关系和系统权限彼此独立。</p></div><el-button v-if="canManage" type="primary" @click="openInvite">＋ 添加成员</el-button></div><div class="member-grid"><article v-for="member in members" :key="member.id" class="soft-card member-card"><el-avatar :src="member.avatarUrl" :size="48">{{member.nickname.slice(0,1)}}</el-avatar><div class="meta"><b>{{member.displayName||member.nickname}}</b><span class="muted">{{enumLabel(member.relationType)}} · {{member.username}}</span><div><el-tag size="small">{{enumLabel(member.memberRole)}}</el-tag><el-tag v-if="member.primary" size="small" type="success" style="margin-left:6px">主要联系人</el-tag></div></div><el-dropdown v-if="canEdit(member)||canTransfer(member)" trigger="click" @command="command"><el-button text>•••</el-button><template #dropdown><el-dropdown-menu><el-dropdown-item v-if="canEdit(member)" :command="`edit:${member.id}`">修改关系与权限</el-dropdown-item><el-dropdown-item v-if="canTransfer(member)" :command="`transfer:${member.id}`">转移 Owner</el-dropdown-item><el-dropdown-item v-if="canEdit(member)" divided :command="`remove:${member.id}`">移除成员</el-dropdown-item></el-dropdown-menu></template></el-dropdown></article></div><el-empty v-if="!members.length" description="暂无家庭成员"/>

<el-dialog v-model="inviteDialog" title="添加家庭成员" width="min(600px,94vw)"><template v-if="!created"><el-steps :active="step" finish-status="success" simple><el-step title="关系"/><el-step title="权限"/><el-step title="邀请账号"/></el-steps><div style="margin-top:24px"><div v-if="step===0" class="choice-grid"><button v-for="relation in relations" :key="relation[0]" class="choice-card" :class="{selected:inviteForm.relationType===relation[0]}" @click="inviteForm.relationType=relation[0]">{{enumLabel(relation[0])}}</button></div><div v-else-if="step===1" class="role-list"><button v-for="role in roles.filter(role=>isOwner||role.value!=='CHILD_ADMIN')" :key="role.value" class="role-choice" :class="{selected:inviteForm.memberRole===role.value}" @click="inviteForm.memberRole=role.value"><b>{{enumLabel(role.value)}}</b><span>{{role.description}}</span></button></div><el-form v-else label-position="top"><el-form-item label="手机号 / 邮箱 / 用户名" required><el-input v-model="inviteForm.invitee" placeholder="已注册账号将收到定向邀请；未注册则生成邀请链接"/></el-form-item><el-alert title="邀请链接只在创建后显示一次，请立即复制发送。" type="info" :closable="false"/></el-form></div></template><el-result v-else icon="success" title="邀请已生成" :sub-title="`${created.childName} · ${enumLabel(created.relationType)} · ${enumLabel(created.memberRole)}`"><template #extra><el-input :model-value="created.inviteUrl" readonly><template #append><el-button @click="copy">复制</el-button></template></el-input></template></el-result><template #footer><el-button @click="inviteDialog=false">{{ uiText('关闭', 'Close') }}</el-button><el-button v-if="!created&&step>0" @click="step--">上一步</el-button><el-button v-if="!created" type="primary" :disabled="step===2&&!inviteForm.invitee.trim()" @click="next">{{step===2?'生成邀请':'下一步'}}</el-button></template></el-dialog>

<el-dialog v-model="editDialog" title="修改成员" width="min(520px,94vw)"><el-form label-position="top"><el-form-item label="显示名称"><el-input v-model="editForm.displayName"/></el-form-item><el-form-item label="家庭关系"><el-select v-model="editForm.relationType"><el-option v-for="relation in relations" :key="relation[0]" :label="enumLabel(relation[0])" :value="relation[0]"/></el-select></el-form-item><el-form-item label="成员权限"><el-select v-model="editForm.memberRole"><el-option v-for="role in roles.filter(role=>isOwner||role.value!=='CHILD_ADMIN')" :key="role.value" :label="enumLabel(role.value)" :value="role.value"/></el-select></el-form-item><el-form-item><el-checkbox v-model="editForm.isPrimary">主要联系人</el-checkbox></el-form-item></el-form><template #footer><el-button @click="editDialog=false">{{ uiText('取消', 'Cancel') }}</el-button><el-button type="primary" @click="saveEdit">{{ uiText('保存', 'Save') }}</el-button></template></el-dialog></div></template>

<style scoped>.choice-grid{display:grid;grid-template-columns:repeat(4,1fr);gap:10px}.choice-card,.role-choice{border:1px solid #dce7e0;background:#fff;border-radius:12px;padding:14px;cursor:pointer}.choice-card.selected,.role-choice.selected{border-color:#318f61;background:#eef9f3}.role-list{display:grid;gap:10px}.role-choice{text-align:left;display:grid;gap:5px}.role-choice span{color:#718078;font-size:13px}@media(max-width:600px){.choice-grid{grid-template-columns:repeat(2,1fr)}}</style>
