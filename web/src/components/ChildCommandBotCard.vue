<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api, apiOrigin } from '@/api/http'
import { t } from '@/utils/language'

const emit = defineEmits<{ saved: [] }>()
const props = defineProps<{childId: EntityId; owner: boolean; name: string}>()
type Settings = {enabled: boolean; platform: 'FEISHU'|'LARK'; appId: string; chats: string[]}
const url = `/api/v1/children/${props.childId}/command-bot`
const callback = `${apiOrigin()}/api/v1/integrations/command-bots/${props.childId}/events`
const form = ref<Settings>({enabled: false, platform: 'FEISHU', appId: '', chats: []})
const saved = ref<Settings|null>(null)
const chats = ref('')
const secret = ref('')
const token = ref('')
const instruction = ref('')
const ready = ref(false)
const busy = ref(false)
const sameApp = computed(() => saved.value?.platform === form.value.platform && saved.value.appId === form.value.appId)
function reset(value: Settings|null) {
  saved.value = value
  if(value) {
    form.value = {...value}
    chats.value = value.chats.join(', ')
  }
  secret.value = ''
  token.value = ''
}
async function load() {
  try { reset(await api<Settings|null>({url})); ready.value = true }
  catch { ElMessage.error(t('读取机器人配置失败', 'Could not load bot settings')) }
}
onMounted(() => { if(props.owner) void load() })
async function save() {
  busy.value = true
  try {
    const value = await api<Settings>({url, method:'PUT', data:{...form.value, chats: chats.value.trim().split(/[,，\s]+/).filter(Boolean), secret:secret.value, token:token.value}})
    reset(value)
    emit('saved')
    instruction.value = ''
    ElMessage.success(t('机器人配置已保存', 'Bot settings saved'))
  } catch { ElMessage.error(t('保存失败，请检查应用凭据和群 ID', 'Check the app credentials and chat IDs')) }
  finally { busy.value = false }
}
async function bind() {
  instruction.value = ''
  try { instruction.value = await api<string>({url:url+'/bind-code', method:'POST'}) }
  catch { ElMessage.error(t('请确认当前儿童已启用命令机器人', 'Check that the command bot is enabled for this child')) }
}
</script>
<template>
  <section class="soft-card form-card" style="margin-top:20px">
    <h3>{{ name }} · {{ t('群命令机器人', 'Group command bot') }}</h3>
    <el-form v-if="owner && ready" label-position="top" :disabled="busy" @submit.prevent="save">
      <el-form-item :label="t('启用群内 /fg 命令','Enable /fg commands')"><el-switch v-model="form.enabled"/></el-form-item>
      <el-form-item :label="t('应用平台','App platform')"><el-radio-group v-model="form.platform"><el-radio-button value="FEISHU">飞书</el-radio-button><el-radio-button value="LARK">Lark</el-radio-button></el-radio-group></el-form-item>
      <el-form-item label="App ID"><el-input v-model.trim="form.appId" placeholder="cli_…"/></el-form-item>
      <el-form-item label="App Secret"><el-input v-model="secret" type="password" autocomplete="new-password" :placeholder="sameApp?t('已配置，留空保留','Configured. Leave blank to keep'):''"/></el-form-item>
      <el-form-item label="Verification Token"><el-input v-model="token" type="password" autocomplete="new-password" :placeholder="sameApp?t('已配置，留空保留','Configured. Leave blank to keep'):''"/></el-form-item>
      <el-form-item :label="t('允许执行命令的群 ID','Allowed chat IDs')"><el-input v-model="chats" placeholder="oc_xxx, oc_yyy"/></el-form-item>
      <el-form-item :label="t('事件回调地址','Event callback URL')"><el-input :model-value="callback" readonly/></el-form-item>
      <p>{{ t('保存并启用后，在开放平台订阅 im.message.receive_v1，使用上方 HTTPS 地址和明文事件模式，并将机器人加入允许的群。','Save and enable the bot, subscribe to im.message.receive_v1 using the HTTPS callback and unencrypted events, then add the bot to an allowed group.') }}</p>
      <el-button native-type="submit" type="primary" :loading="busy">{{ t('保存命令机器人','Save command bot') }}</el-button>
    </el-form>
    <el-button v-if="owner && !ready" @click="load">{{ t('重新加载配置','Reload settings') }}</el-button>
    <p v-if="!owner || saved?.enabled"><el-button @click="bind">{{ t('生成此儿童的机器人绑定码','Generate binding code for this child') }}</el-button></p>
    <p v-if="instruction">{{ t('请在授权群内发送，10 分钟有效','Send in an allowed group within 10 minutes') }} <code>{{ instruction }}</code></p>
  </section>
</template>
