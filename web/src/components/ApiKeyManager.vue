<script setup lang="ts">
import {computed, onMounted, reactive, ref} from 'vue'
import {isAxiosError} from 'axios'
import {ElMessage, ElMessageBox} from 'element-plus'
import {childApi} from '@/api'
import {apiKeysApi} from '@/api/apiKeys'
import type {ApiKeyScope, ApiKeyScopeOption, ApiKeyView, CreateApiKeyRequest} from '@/api/apiKeys'
import type {ChildSummary} from '@/types'

const keys = ref<ApiKeyView[]>([])
const children = ref<ChildSummary[]>([])
const scopeOptions = ref<ApiKeyScopeOption[]>([])
const loading = ref(false)
const creating = ref(false)
const revoking = ref<string | null>(null)
const error = ref('')
const formError = ref('')
const createVisible = ref(false)
const secretVisible = ref(false)
const createdSecret = ref('')
const createdName = ref('')
const form = reactive<CreateApiKeyRequest>({name: '', scopes: [], childIds: [], expiresInDays: 90})
const writeScopes = computed(() => scopeOptions.value.filter(scope => scope.code.endsWith('_WRITE')))
const readScopes = computed(() => scopeOptions.value.filter(scope => !scope.code.endsWith('_WRITE')))
const hasWrite = computed(() => form.scopes.some(scope => scope.endsWith('_WRITE')))
const apiOrigin = (import.meta.env.VITE_API_BASE_URL || location.origin).replace(/\/$/, '')
const example = `curl -H 'X-API-Key: <你的 API Key>' '${apiOrigin}/api/v1/agent/me'`
const statusNames = {ACTIVE: '使用中', EXPIRED: '已过期', REVOKED: '已撤销'}

function message(e: unknown, fallback: string) {
  return isAxiosError(e) && typeof e.response?.data?.message === 'string' ? e.response.data.message : fallback
}

function formatDate(value: string | null) {
  if (!value) return '尚未使用'
  const normalized = /(?:Z|[+-]\d{2}:?\d{2})$/i.test(value) ? value : `${value}Z`
  const date = new Date(normalized)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString('zh-CN', {hour12: false})
}

function childName(id: string) {
  return children.value.find(child => String(child.childId) === id)?.name || `儿童 ${id}`
}

function scopeLabel(code: ApiKeyScope) {
  return scopeOptions.value.find(scope => scope.code === code)?.label || code
}

async function load() {
  if (loading.value) return
  loading.value = true
  error.value = ''
  try {
    const [rows, availableScopes, childRows] = await Promise.all([apiKeysApi.list(), apiKeysApi.scopes(), childApi.mine()])
    keys.value = rows
    scopeOptions.value = availableScopes
    children.value = childRows
  } catch (e) {
    error.value = message(e, 'API Key 加载失败，请重试')
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, {name: '', childIds: [], scopes: ['CHILD_READ', 'DAILY_READ', 'TASK_READ', 'ALERT_READ'], expiresInDays: 90})
  formError.value = ''
  createVisible.value = true
}

async function createKey() {
  if (creating.value) return
  formError.value = ''
  if (!form.name.trim()) { formError.value = '请填写密钥名称'; return }
  if (!form.childIds.length) { formError.value = '请至少选择一位儿童'; return }
  if (!form.scopes.length) { formError.value = '请至少选择一项操作权限'; return }
  if (!Number.isInteger(form.expiresInDays) || form.expiresInDays < 1 || form.expiresInDays > 365) {
    formError.value = '有效期应为 1 至 365 天'; return
  }
  creating.value = true
  try {
    const result = await apiKeysApi.create({...form, name: form.name.trim(), scopes: [...form.scopes], childIds: [...form.childIds]})
    createdSecret.value = result.secret
    createdName.value = result.apiKey.name
    createVisible.value = false
    secretVisible.value = true
    await load()
  } catch (e) {
    formError.value = message(e, '创建失败，请重试')
  } finally {
    creating.value = false
  }
}

async function copySecret() {
  try {
    await navigator.clipboard.writeText(createdSecret.value)
    ElMessage.success('API Key 已复制')
  } catch {
    ElMessage.warning('浏览器无法自动复制，请选中密钥手动复制')
  }
}

function clearSecret() {
  createdSecret.value = ''
  createdName.value = ''
}

async function revoke(key: ApiKeyView) {
  if (revoking.value) return
  try {
    await ElMessageBox.confirm(`撤销“${key.name}”后，使用此密钥的 Agent 将无法继续访问。此操作无法恢复。`, '撤销 API Key', {
      confirmButtonText: '撤销密钥', cancelButtonText: '取消', type: 'warning',
    })
  } catch { return }
  revoking.value = key.id
  try {
    await apiKeysApi.revoke(key.id)
    ElMessage.success('API Key 已撤销')
    await load()
  } catch (e) {
    ElMessage.error(message(e, '撤销失败，请重试'))
  } finally {
    revoking.value = null
  }
}

onMounted(load)
</script>

<template>
  <section class="soft-card api-key-manager" aria-labelledby="api-key-title" v-loading="loading">
    <div class="key-heading">
      <div><h3 id="api-key-title">API Key · Agent 接入</h3><p class="muted">为 Agent 授予指定儿童和操作权限，协助记录与维护儿童关爱信息。</p></div>
      <div class="heading-actions"><el-button :disabled="loading" @click="load">刷新</el-button><el-button type="primary" :disabled="loading || !!error || !children.length" @click="openCreate">创建 API Key</el-button></div>
    </div>
    <el-alert v-if="error" :title="error" type="error" :closable="false" class="key-alert" />
    <el-alert title="密钥权限同时受你的儿童成员权限约束；成员权限变化后，Agent 可执行的操作也会随之变化。" type="info" :closable="false" class="key-alert" />
    <p v-if="!loading && !error && !children.length" class="muted">请先创建或加入儿童档案，再为 Agent 授权。</p>
    <el-empty v-if="!loading && !error && !keys.length" description="还没有 API Key" :image-size="70" />
    <div v-if="keys.length" class="key-list">
      <article v-for="key in keys" :key="key.id" class="key-row">
        <div class="key-summary">
          <div class="key-name"><strong>{{ key.name }}</strong><el-tag size="small" :type="key.status === 'ACTIVE' ? 'success' : 'info'">{{ statusNames[key.status] }}</el-tag></div>
          <code>{{ key.prefix }}…</code>
        </div>
        <div class="key-permissions"><span class="field-label">授权儿童</span><div class="tags"><el-tag v-for="id in key.childIds" :key="id" type="info" size="small">{{ childName(id) }}</el-tag></div><span class="field-label">操作权限</span><div class="tags"><el-tag v-for="scope in key.scopes" :key="scope" :type="scope.endsWith('_WRITE') ? 'warning' : 'info'" size="small">{{ scopeLabel(scope) }}</el-tag></div></div>
        <div class="key-times"><div>创建于 {{ formatDate(key.createdAt) }}</div><div>到期时间 {{ formatDate(key.expiresAt) }}</div><div>最近使用 {{ formatDate(key.lastUsedAt) }}</div><div v-if="key.lastUsedIp">最近来源 {{ key.lastUsedIp }}</div><div v-if="key.revokedAt">撤销于 {{ formatDate(key.revokedAt) }}</div></div>
        <div class="key-actions"><el-button v-if="key.status !== 'REVOKED'" type="danger" plain size="small" :disabled="revoking !== null && revoking !== key.id" :loading="revoking === key.id" @click="revoke(key)">撤销</el-button></div>
      </article>
    </div>
    <details class="connection-help"><summary>如何连接 Agent</summary><p>将密钥保存到 Agent 的密钥配置中，通过 <code>X-API-Key</code> 请求头调用 Agent API。以下请求可查看当前授权。</p><pre>{{ example }}</pre><p>完整密钥只在创建时展示一次。丢失后请撤销并重新创建。</p></details>

    <el-dialog v-model="createVisible" title="创建 API Key" width="min(640px, 94vw)" :close-on-click-modal="false" :close-on-press-escape="!creating" :show-close="!creating" destroy-on-close>
      <el-form label-position="top" @submit.prevent="createKey">
        <el-alert v-if="formError" :title="formError" type="error" :closable="false" class="key-alert" />
        <el-form-item label="密钥名称" required><el-input v-model="form.name" maxlength="64" show-word-limit placeholder="例如：家庭关爱 Agent" :disabled="creating" /></el-form-item>
        <el-form-item label="授权儿童" required><el-select v-model="form.childIds" multiple placeholder="选择允许 Agent 访问的儿童" :disabled="creating" class="full-width"><el-option v-for="child in children" :key="child.childId" :label="child.name" :value="String(child.childId)" /></el-select></el-form-item>
        <el-form-item label="操作权限" required>
          <el-checkbox-group v-model="form.scopes" :disabled="creating" class="scope-group">
            <div class="scope-section"><strong>读取信息</strong><el-checkbox v-for="scope in readScopes" :key="scope.code" :value="scope.code"><span class="scope-label">{{ scope.label }}<small>{{ scope.description }}</small></span></el-checkbox></div>
            <div class="scope-section"><strong>修改信息</strong><el-checkbox v-for="scope in writeScopes" :key="scope.code" :value="scope.code"><span class="scope-label">{{ scope.label }}<small>{{ scope.description }}</small></span></el-checkbox></div>
          </el-checkbox-group>
        </el-form-item>
        <el-alert v-if="hasWrite" title="已选择修改权限，Agent 可以写入关爱记录或更新任务、告警状态。请确认这些操作符合你的授权意图。" type="warning" :closable="false" class="key-alert" />
        <el-form-item label="有效期（天）" required><el-input-number v-model="form.expiresInDays" :min="1" :max="365" :step="1" :precision="0" :disabled="creating" /><span class="expiry-hint muted">1–365 天，默认 90 天</span></el-form-item>
      </el-form>
      <template #footer><el-button :disabled="creating" @click="createVisible = false">取消</el-button><el-button type="primary" :loading="creating" @click="createKey">创建密钥</el-button></template>
    </el-dialog>

    <el-dialog v-model="secretVisible" title="API Key 已创建" width="min(620px, 94vw)" :close-on-click-modal="false" destroy-on-close @close="clearSecret">
      <el-alert title="请立即保存完整密钥，关闭后无法再次查看。" type="warning" :closable="false" />
      <p>密钥名称：<strong>{{ createdName }}</strong></p>
      <el-input :model-value="createdSecret" type="textarea" readonly :rows="3" aria-label="完整 API Key" class="secret-value" />
      <p class="muted">可随时在列表中撤销这把密钥。</p>
      <template #footer><el-button @click="secretVisible = false">我已保存，关闭</el-button><el-button type="primary" @click="copySecret">复制密钥</el-button></template>
    </el-dialog>
  </section>
</template>

<style scoped>
.api-key-manager{margin-top:20px}.key-heading{display:flex;justify-content:space-between;align-items:flex-start;gap:20px}.key-heading h3{margin:0 0 8px}.key-heading p{margin:0;line-height:1.7}.heading-actions{display:flex;flex-shrink:0}.key-alert{margin:16px 0}.key-list{margin-top:20px}.key-row{display:grid;grid-template-columns:minmax(130px,1fr) minmax(200px,2fr) minmax(200px,1.5fr) auto;gap:20px;padding:20px 0;border-top:1px solid #e5ece8}.key-summary code{font-size:12px;color:#718078;overflow-wrap:anywhere}.key-name{display:flex;gap:8px;align-items:center;flex-wrap:wrap;margin-bottom:10px}.key-name strong{overflow-wrap:anywhere}.field-label{font-size:12px;color:#718078;display:block;margin-bottom:6px}.tags{display:flex;flex-wrap:wrap;gap:5px;margin-bottom:10px}.tags:last-child{margin-bottom:0}.key-times{font-size:12px;color:#718078;line-height:1.9;overflow-wrap:anywhere}.key-actions{display:flex;align-items:flex-start}.connection-help{border-top:1px solid #e5ece8;margin-top:8px;padding-top:16px;font-size:13px}.connection-help summary{cursor:pointer;font-weight:600}.connection-help p{color:#718078;line-height:1.8}.connection-help pre{white-space:pre-wrap;overflow-wrap:anywhere;background:#f5f8f6;border-radius:8px;padding:14px}.scope-group{width:100%;display:grid;grid-template-columns:1fr 1fr;gap:20px}.scope-section{display:flex;flex-direction:column;gap:12px}.scope-section>strong{font-size:13px;color:#526174}.scope-section :deep(.el-checkbox){margin:0;height:auto;white-space:normal;align-items:flex-start;line-height:1.5}.scope-section :deep(.el-checkbox__input){margin-top:3px}.scope-label{display:block;line-height:1.5}.scope-label small{display:block;font-size:12px;color:#819087;margin-top:3px}.full-width{width:100%}.expiry-hint{font-size:12px;margin-left:12px}.secret-value{margin-top:8px}.secret-value :deep(textarea){font-family:monospace;word-break:break-all}
@media(max-width:1100px){.key-row{grid-template-columns:minmax(120px,1fr) minmax(180px,2fr);gap:14px}.key-times{grid-column:1/2}.key-actions{justify-content:flex-end}}
@media(max-width:600px){.key-heading{flex-direction:column;gap:14px}.heading-actions{width:100%}.key-row{grid-template-columns:1fr}.key-times{grid-column:auto}.key-actions{justify-content:flex-start}.scope-group{grid-template-columns:1fr}.expiry-hint{display:block;margin:6px 0 0}.api-key-manager{padding:16px}}
</style>
