<script setup lang="ts">
import{ref}from'vue';import{authApi}from'@/api';import{useAuthStore}from'@/stores/auth';import type{FeishuBindCode}from'@/types';import{ElMessage}from'element-plus';
import { isAxiosError } from 'axios'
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
const editingContacts = ref(false), savingContacts = ref(false)
const phone = ref(''), email = ref('')
function editContacts() {
  phone.value = auth.user?.phone ?? ''
  email.value = auth.user?.email ?? ''
  editingContacts.value = true
}
async function saveContacts() {
  if (savingContacts.value) return
  if (phone.value && !/^[+]?[0-9][0-9 -]{4,29}[0-9]$/.test(phone.value.trim())) {
    ElMessage.warning(t('请输入有效的手机号，可包含国际区号', 'Enter a valid phone number, optionally with a country code'))
    return
  }
  savingContacts.value = true
  try {
    await auth.updateContacts(phone.value.trim(), email.value.trim())
    editingContacts.value = false
    ElMessage.success(t('联系方式已保存', 'Contact details saved'))
  } catch (error) {
    const conflict = isAxiosError(error) && error.response?.status === 409
    ElMessage.error(conflict ? t('手机号或邮箱已被使用', 'Phone number or email already in use') : t('保存失败，请检查联系方式后重试', 'Could not save. Check your contact details and retry.'))
  } finally { savingContacts.value = false }
}
const defaultBotStatus = ref<'loading' | 'configured' | 'unconfigured' | 'error'>('loading')
async function loadDefaultBotStatus() {
  defaultBotStatus.value = 'loading'
  binding.value = null
  try {
    defaultBotStatus.value = await authApi.feishuBindStatus() ? 'configured' : 'unconfigured'
  } catch {
    defaultBotStatus.value = 'error'
  }
}
watch(activeTab, tab => { if (tab === 'bots') void loadDefaultBotStatus() })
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
          <p v-if="!editingContacts" class="muted">{{ t('手机号', 'Phone') }} {{ auth.user?.phone || t('未设置', 'Not set') }} · {{ t('邮箱', 'Email') }} {{ auth.user?.email || t('未设置', 'Not set') }}</p>
          <el-button v-if="!editingContacts" @click="editContacts">{{ t('编辑联系方式', 'Edit contact details') }}</el-button>
          <el-form v-else label-position="top" :disabled="savingContacts" @submit.prevent="saveContacts">
            <el-form-item :label="t('手机号', 'Phone number')"><el-input v-model.trim="phone" type="tel" autocomplete="tel" maxlength="32" clearable /></el-form-item>
            <el-form-item :label="t('邮箱', 'Email')"><el-input v-model.trim="email" type="email" autocomplete="email" maxlength="128" clearable /></el-form-item>
            <el-button @click="editingContacts=false">{{ t('取消', 'Cancel') }}</el-button>
            <el-button native-type="submit" type="primary" :loading="savingContacts">{{ t('保存联系方式', 'Save contact details') }}</el-button>
          </el-form>
        </div>
        <ChangePasswordCard />
      </el-tab-pane>

      <el-tab-pane name="bots" :label="t('飞书机器人', 'Feishu bots')" lazy>
        <ChildCommandBotCard v-if="children.current" :key="children.current.childId + children.current.memberRole"
          :child-id="children.current.childId" :name="children.current.name"
          :owner="children.current.memberRole === 'CHILD_OWNER'" @saved="botRevision++" />
        <div class="soft-card form-card">
          <h3>{{ t('部署默认机器人', 'Deployment default bot') }}</h3>
          <p v-if="defaultBotStatus === 'unconfigured'" class="muted">{{ t('未配置', 'Not configured') }}</p>
          <el-button v-else-if="defaultBotStatus === 'error'" @click="loadDefaultBotStatus">{{ t('读取状态失败，重试', 'Could not load status. Retry') }}</el-button>
          <p v-else-if="defaultBotStatus === 'loading'" class="muted">{{ t('加载中…', 'Loading…') }}</p>
          <template v-else>
            <p class="muted">{{ t('此入口仅用于服务器配置的默认机器人。绑定当前儿童时，请使用带有儿童姓名的机器人卡片。', 'Use this code only with the server-configured default bot. To bind a child’s bot, use the card showing the child’s name.') }}</p>
            <el-button type="primary" :loading="loading" @click="generate">{{ t('生成部署默认机器人绑定码', 'Generate default bot binding code') }}</el-button>
            <el-alert v-if="binding" style="margin-top:18px" type="success" :closable="false" :title="t('绑定码 10 分钟内有效', 'Binding code expires in 10 minutes')">
              <p><code>{{ binding.instruction }}</code></p>
              <el-button size="small" @click="copy">{{ t('复制命令', 'Copy command') }}</el-button>
            </el-alert>
          </template>
        </div>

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
