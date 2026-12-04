<script setup lang="ts">
import{ref}from'vue';import{authApi}from'@/api';import{useAuthStore}from'@/stores/auth';import type{FeishuBindCode}from'@/types';import{ElMessage}from'element-plus';
import ApiKeyManager from '@/components/ApiKeyManager.vue';
const auth=useAuthStore(),binding=ref<FeishuBindCode|null>(null),loading=ref(false);
async function generate(){loading.value=true;try{binding.value=await authApi.feishuBindCode()}finally{loading.value=false}}
async function copy(){if(binding.value){await navigator.clipboard.writeText(binding.value.instruction);ElMessage.success('绑定命令已复制')}}
</script>
<template><div><h1 class="page-title">账号设置</h1><p class="page-subtitle">管理登录账号、飞书机器人身份绑定与 Agent 接入授权。</p><div class="soft-card form-card"><h3>账号信息</h3><p><b>{{auth.user?.nickname}}</b> · {{auth.user?.username}}</p><p class="muted">手机号 {{auth.user?.phone||'未设置'}} · Email {{auth.user?.email||'未设置'}}</p></div><div class="soft-card form-card" style="margin-top:20px"><h3>飞书机器人</h3><p class="muted">绑定必须由当前飞书发送者在已授权群中完成，不支持直接填写 Open ID。</p><el-button type="primary" :loading="loading" @click="generate">生成一次性绑定码</el-button><el-alert v-if="binding" style="margin-top:18px" type="success" :closable="false" title="绑定码 10 分钟内有效"><p><code>{{binding.instruction}}</code></p><el-button size="small" @click="copy">复制命令</el-button></el-alert></div><ApiKeyManager /></div></template>
