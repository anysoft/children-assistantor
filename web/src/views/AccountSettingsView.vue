<script setup lang="ts">
import{ref}from'vue';import{authApi}from'@/api';import{useAuthStore}from'@/stores/auth';import type{FeishuBindCode}from'@/types';import{ElMessage}from'element-plus';
import ChildCommandBotCard from '@/components/ChildCommandBotCard.vue'
import ChildAlertRouteCard from '@/components/ChildAlertRouteCard.vue'
import { useChildrenStore } from '@/stores/children'
import { onMounted, watch } from 'vue'
const botRevision = ref(0)
const activeTab = ref('account')
const children = useChildrenStore()
watch(() => children.current?.memberRole, role => {
  if (activeTab.value === 'alerts' && role !== 'CHILD_OWNER') activeTab.value = 'account'
})
onMounted(() => { if (!children.children.length) void children.load() })
import ApiKeyManager from '@/components/ApiKeyManager.vue';
import ChangePasswordCard from '@/components/ChangePasswordCard.vue'
import { t } from '@/utils/language'
const auth=useAuthStore(),binding=ref<FeishuBindCode|null>(null),loading=ref(false);
async function generate(){loading.value=true;try{binding.value=await authApi.feishuBindCode()}finally{loading.value=false}}
async function copy(){if(binding.value){await navigator.clipboard.writeText(binding.value.instruction);ElMessage.success('绑定命令已复制')}}
</script>
<template>
  <section>
    <h1 class="page-title">{{ t('账号设置', 'Account settings') }}</h1>
    <el-tabs v-model="activeTab">
      <el-tab-pane name="account" :label="t('账号与安全', 'Account & security')">
        <div class="soft-card form-card">
          <h3>{{ t('账号信息', 'Account details') }}</h3>
          <p><b>{{ auth.user?.nickname }}</b> · {{ auth.user?.username }}</p>
          <p class="muted">{{ t('手机号', 'Phone') }} {{ auth.user?.phone || t('未设置', 'Not set') }} · Email {{ auth.user?.email || t('未设置', 'Not set') }}</p>
        </div>
        <ChangePasswordCard />
      </el-tab-pane>

      <el-tab-pane name="bots" :label="t('飞书机器人', 'Feishu bots')" lazy>
        <div class="soft-card form-card">
          <h3>{{ t('部署默认机器人', 'Deployment default bot') }}</h3>
          <p class="muted">{{ t('请在已授权飞书群中用自己的账号完成绑定。', 'Complete binding with your own account in an authorized Feishu group.') }}</p>
          <el-button type="primary" :loading="loading" @click="generate">{{ t('生成一次性绑定码', 'Generate one-time binding code') }}</el-button>
          <el-alert v-if="binding" style="margin-top:18px" type="success" :closable="false" :title="t('绑定码 10 分钟内有效', 'Binding code expires in 10 minutes')">
            <p><code>{{ binding.instruction }}</code></p>
            <el-button size="small" @click="copy">{{ t('复制命令', 'Copy command') }}</el-button>
          </el-alert>
        </div>
        <ChildCommandBotCard v-if="children.current" :key="children.current.childId + children.current.memberRole"
          :child-id="children.current.childId" :name="children.current.name"
          :owner="children.current.memberRole === 'CHILD_OWNER'" @saved="botRevision++" />
      </el-tab-pane>

      <el-tab-pane v-if="children.current?.memberRole === 'CHILD_OWNER'" name="alerts" :label="t('告警投递', 'Alert delivery')" lazy>
        <ChildAlertRouteCard :key="children.current.childId" :child-id="children.current.childId"
          :name="children.current.name" :bot-revision="botRevision" />
      </el-tab-pane>

      <el-tab-pane name="api" :label="t('API 授权', 'API access')" lazy>
        <ApiKeyManager />
      </el-tab-pane>
    </el-tabs>
  </section>
</template>
