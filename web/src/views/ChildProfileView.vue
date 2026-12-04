<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { EditPen } from '@element-plus/icons-vue'
import DevelopmentSummaryCard from '@/components/DevelopmentSummaryCard.vue'
import { childApi } from '@/api'
import { useChildrenStore } from '@/stores/children'
import { t } from '@/utils/language'
import type { Child } from '@/types'

const route = useRoute()
const router = useRouter()
const store = useChildrenStore()
const id = computed(() => String(route.params.childId))
const creating = computed(() => id.value === 'new')
const role = computed(() => store.children.find(c => String(c.childId) === id.value)?.memberRole ?? '')
const canEdit = computed(() => creating.value || ['CHILD_OWNER', 'CHILD_ADMIN'].includes(role.value))
const profile = ref<Child>()
const editing = ref(false)
const saving = ref(false)
const failed = ref(false)
const localZone = Intl.DateTimeFormat().resolvedOptions().timeZone || 'Asia/Shanghai'
const zones = Intl.supportedValuesOf?.('timeZone') ?? ['Asia/Shanghai', 'Asia/Hong_Kong', 'Asia/Taipei', 'Asia/Singapore', 'Europe/London', 'America/New_York']
const zoneOptions = computed(() => [...new Set([form.value.timezone || localZone, 'Asia/Shanghai', 'UTC', ...zones])])
function defaults(): Partial<Child> {
  return { name: '', nickname: '', gender: 'UNKNOWN', birthday: '', timezone: localZone, schoolName: '', gradeName: '', className: '', status: 'ACTIVE' }
}
const form = ref(defaults())
const genderOptions = computed(() => ({ MALE: t('男', 'Male'), FEMALE: t('女', 'Female'), UNKNOWN: t('未指定', 'Unspecified') }))
const schoolFields = computed(() => [
  { key: 'schoolName', label: t('学校', 'School') },
  { key: 'gradeName', label: t('年级', 'Grade') },
  { key: 'className', label: t('班级', 'Class') },
] as const)

watch(id, async (childId, _, onCleanup) => {
  let current = true
  onCleanup(() => { current = false })
  profile.value = undefined
  editing.value = false
  failed.value = false
  form.value = defaults()
  if (childId === 'new') return
  try {
    const result = await childApi.get(childId)
    if (current) profile.value = result
  } catch { if (current) failed.value = true }
}, { immediate: true })

function edit() {
  form.value = { ...profile.value }
  editing.value = true
}
async function save() {
  if (!canEdit.value || saving.value) return
  if (!form.value.name?.trim()) return ElMessage.warning(t('请输入姓名', 'Enter a name'))
  const childId = id.value
  saving.value = true
  try {
    const saved = creating.value ? await childApi.create(form.value) : await childApi.update(childId, form.value)
    if (id.value !== childId) return
    profile.value = saved
    editing.value = false
    if (childId === 'new') {
      store.select(saved.id)
      await router.replace(`/app/children/${saved.id}/profile`)
    }
    await store.load()
    ElMessage.success(t('儿童档案已保存', 'Child profile saved'))
  } finally { saving.value = false }
}
</script>

<template>
  <section>
    <div class="title-row">
      <h1 class="page-title">{{ creating ? t('添加儿童', 'Add child') : editing ? t('编辑儿童档案', 'Edit child profile') : t('儿童概览', 'Child overview') }}</h1>
      <el-button v-if="profile && canEdit && !editing" :icon="EditPen" @click="edit">{{ t('编辑档案', 'Edit profile') }}</el-button>
    </div>

    <div v-if="creating || (editing && canEdit)" class="soft-card form-card">
      <el-form label-position="top" :model="form" :disabled="saving" @submit.prevent="save">
        <div class="form-grid">
          <el-form-item :label="t('姓名', 'Name')" required><el-input v-model="form.name" /></el-form-item>
          <el-form-item :label="t('昵称', 'Nickname')"><el-input v-model="form.nickname" /></el-form-item>
          <el-form-item :label="t('性别', 'Gender')" required><el-select v-model="form.gender"><el-option v-for="(label, key) in genderOptions" :key="key" :label="label" :value="key" /></el-select></el-form-item>
          <el-form-item :label="t('生日', 'Birthday')"><el-date-picker v-model="form.birthday" type="date" value-format="YYYY-MM-DD" /></el-form-item>
          <el-form-item v-for="field in schoolFields" :key="field.key" :label="field.label"><el-input v-model="form[field.key]" /></el-form-item>
          <el-form-item :label="t('时区', 'Time zone')" required><el-select v-model="form.timezone" filterable><el-option v-for="zone in zoneOptions" :key="zone" :label="zone" :value="zone" /></el-select></el-form-item>
        </div>
        <div class="bottom-actions">
          <el-button v-if="!creating" @click="editing = false">{{ t('取消', 'Cancel') }}</el-button>
          <el-button native-type="submit" type="primary" :loading="saving">{{ t('保存档案', 'Save profile') }}</el-button>
        </div>
      </el-form>
    </div>
    <template v-else-if="profile">
      <article class="soft-card profile-card">
        <header class="identity">
          <el-avatar :size="56" :src="profile.avatarUrl">{{ profile.name.slice(0, 1) }}</el-avatar>
          <div><h2>{{ profile.name }}</h2><p v-if="profile.nickname">{{ t('昵称', 'Nickname') }} · {{ profile.nickname }}</p></div>
        </header>
        <dl>
          <div><dt>{{ t('生日', 'Birthday') }}</dt><dd>{{ profile.birthday || '—' }}</dd></div>
          <div><dt>{{ t('性别', 'Gender') }}</dt><dd>{{ genderOptions[profile.gender as keyof typeof genderOptions] || genderOptions.UNKNOWN }}</dd></div>
          <div><dt>{{ t('时区', 'Time zone') }}</dt><dd>{{ profile.timezone || '—' }}</dd></div>
          <div v-for="field in schoolFields" :key="field.key"><dt>{{ field.label }}</dt><dd>{{ profile[field.key] || '—' }}</dd></div>
        </dl>
      </article>
      <DevelopmentSummaryCard v-if="['CHILD_OWNER','CHILD_ADMIN','GUARDIAN'].includes(role)" :child-id="id" />
    </template>
    <el-alert v-else-if="failed" :title="t('档案加载失败，请刷新重试', 'Could not load profile. Refresh to retry.')" type="error" :closable="false" />
    <el-skeleton v-else :rows="3" animated />
  </section>
</template>

<style scoped>
.identity { display: flex; align-items: center; gap: 16px; border-bottom: 1px solid #e3ece7; padding-bottom: 18px; }
.identity .el-avatar { background: #e2f2e9; color: #257250; font-weight: 650; }
.identity h2, .identity p { margin: 0; }
.identity p, dt { color: #62766d; }
.identity p { margin-top: 4px; }
dl { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 20px; margin: 20px 0 0; }
dt { font-size: 13px; }
dd { margin: 4px 0 0; overflow-wrap: anywhere; }
@media (max-width: 650px) { dl { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
</style>
