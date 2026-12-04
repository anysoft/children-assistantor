<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '@/api/http'
import { t } from '@/utils/language'

const props = defineProps<{ childId: EntityId; name: string; botRevision: number }>()
type Route = {
  mode: 'DEFAULT' | 'OFF' | 'WEBHOOK' | 'APP_BOT'
  platform: 'FEISHU' | 'LARK'
  minimum: 'INFO' | 'NOTICE' | 'WARNING' | 'CRITICAL'
  chatId: string | null
  hasWebhook: boolean
  signed: boolean
}
const url = `/api/v1/children/${props.childId}/alert-route`
const form = ref<Route>()
const savedPlatform = ref<Route['platform']>()
const webhook = ref('')
const secret = ref('')
const clearSecret = ref(false)
const busy = ref(false)
const failed = ref(false)
const samePlatform = computed(() => form.value?.platform === savedPlatform.value)
const levels = { INFO: '信息', NOTICE: '提醒', WARNING: '警告', CRITICAL: '紧急' }
function reset(result: Route) {
  form.value = result
  savedPlatform.value = result.platform
  webhook.value = ''
  secret.value = ''
  clearSecret.value = false
}
async function load() {
  failed.value = false
  try { reset(await api<Route>({ url })) } catch { failed.value = true }
}
async function save() {
  if (!form.value) return
  busy.value = true
  try {
    const webhookFields = form.value.mode === 'WEBHOOK'
      ? { webhook: webhook.value, secret: secret.value, clearSecret: clearSecret.value }
      : {}
    reset(await api<Route>({ url, method: 'PUT', data: { ...form.value, ...webhookFields } }))
    ElMessage.success(t('群告警设置已保存', 'Group alert settings saved'))
  } catch { ElMessage.error(t('保存失败，请检查投递方式、群授权和操作权限', 'Save failed. Check the delivery settings, chat authorization and permissions.')) }
  finally { busy.value = false }
}
const authorizedChats = ref<string[]>([])
const chatsFailed = ref(false)
watch(() => [props.botRevision, form.value?.mode], async (_, __, onCleanup) => {
  if (form.value?.mode !== 'APP_BOT') return
  let active = true
  onCleanup(() => { active = false })
  authorizedChats.value = []
  chatsFailed.value = false
  try {
    const bot = await api<{ enabled: boolean; chats: string[] } | null>({url: `/api/v1/children/${props.childId}/command-bot`})
    if (!active) return
    authorizedChats.value = bot?.enabled ? bot.chats : []
    if (!authorizedChats.value.includes(form.value?.chatId ?? '') && form.value) form.value.chatId = null
  } catch { if (active) chatsFailed.value = true }
})
onMounted(load)
</script>

<template>
  <section class="soft-card form-card" style="margin-top:20px">
    <h3>{{ name }} · {{ t('群告警设置', 'Group alert settings') }}</h3>
    <el-button v-if="failed" @click="load">{{ t('加载失败，重试', 'Loading failed. Retry') }}</el-button>
    <el-form v-if="form" label-position="top" :disabled="busy" @submit.prevent="save">
      <el-form-item :label="t('群告警投递方式', 'Group delivery')">
        <el-select v-model="form.mode">
          <el-option value="DEFAULT" :label="t('使用部署默认设置', 'Use deployment defaults')" />
          <el-option value="OFF" :label="t('关闭群告警', 'Disable group alerts')" />
          <el-option value="APP_BOT" :label="t('使用应用机器人', 'Use application bot')" />
          <el-option value="WEBHOOK" :label="t('发送到指定群机器人', 'Send to a group webhook')" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="form.mode !== 'OFF'" :label="t('最低告警等级', 'Minimum alert level')">
        <el-select v-model="form.minimum"><el-option v-for="(label, level) in levels" :key="level" :value="level" :label="t(label, level)" /></el-select>
      </el-form-item>
      <el-form-item v-if="form.mode === 'APP_BOT'" :label="t('接收告警的授权群', 'Authorized alert chat')">
        <el-select v-model="form.chatId" :placeholder="t('选择一个授权群', 'Select an authorized chat')">
          <el-option v-for="chat in authorizedChats" :key="chat" :value="chat" :label="chat" />
        </el-select>
        <p v-if="chatsFailed">{{ t('读取授权群失败，请重新加载页面', 'Could not load chats. Reload the page.') }}</p>
        <p v-else-if="!authorizedChats.length">{{ t('请先在群命令机器人设置中启用应用并添加授权群', 'Enable the command bot and add an allowed chat first.') }}</p>
      </el-form-item>
      <template v-if="form.mode === 'WEBHOOK'">
        <el-form-item :label="t('机器人平台', 'Bot platform')"><el-radio-group v-model="form.platform"><el-radio-button value="FEISHU">飞书</el-radio-button><el-radio-button value="LARK">Lark</el-radio-button></el-radio-group></el-form-item>
        <el-form-item label="Webhook">
          <el-input v-model="webhook" type="password" autocomplete="off" :placeholder="samePlatform && form.hasWebhook ? t('已配置，留空保留', 'Configured. Leave blank to keep') : t('粘贴群机器人的 Webhook 地址或 token', 'Paste the bot webhook URL or token')" />
        </el-form-item>
        <el-form-item :label="t('签名密钥（可选）', 'Signing secret (optional)')">
          <el-input v-model="secret" type="password" autocomplete="off" :placeholder="samePlatform && form.signed ? t('已配置，留空保留', 'Configured. Leave blank to keep') : ''" />
          <el-checkbox v-if="samePlatform && form.signed && !secret" v-model="clearSecret">{{ t('移除已保存的签名密钥', 'Remove saved signing secret') }}</el-checkbox>
        </el-form-item>
      </template>
      <el-button native-type="submit" type="primary" :disabled="form.mode === 'APP_BOT' && !authorizedChats.includes(form.chatId ?? '')" :loading="busy">{{ t('保存群告警设置', 'Save group alert settings') }}</el-button>
    </el-form>
  </section>
</template>
