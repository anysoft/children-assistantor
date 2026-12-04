<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { isAxiosError } from 'axios'
import { api } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { t } from '@/utils/language'

const auth = useAuthStore()
const router = useRouter()
const form = reactive({ currentPassword: '', newPassword: '', confirmation: '' })
const saving = ref(false)
const error = ref('')

async function changePassword() {
  if (saving.value) return
  error.value = ''
  if (!form.currentPassword.trim() || form.newPassword.trim().length < 8 ||
      new TextEncoder().encode(form.newPassword).length > 72) {
    error.value = t('请输入当前密码和至少 8 个字符、最多 72 字节的新密码。',
      'Enter your current password and a new password of at least 8 characters and at most 72 bytes.')
    return
  }
  if (form.newPassword !== form.confirmation || form.newPassword === form.currentPassword) {
    error.value = t('两次新密码需一致，且必须与当前密码不同。',
      'Confirm your new password and make sure it differs from the current password.')
    return
  }
  saving.value = true
  try {
    await api<void>({
      url: '/api/v1/auth/me/password',
      method: 'PUT',
      data: { currentPassword: form.currentPassword, newPassword: form.newPassword },
    })
    Object.assign(form, { currentPassword: '', newPassword: '', confirmation: '' })
    await auth.logout()
    ElMessage.success(t('密码已修改，请重新登录。', 'Password changed. Please sign in again.'))
    await router.replace('/login')
  } catch (cause) {
    error.value = isAxiosError(cause) && cause.response?.status === 400
      ? t('请检查当前密码和新密码。', 'Check your current and new passwords.')
      : t('暂时无法修改密码，请稍后重试。', 'Could not change your password. Please try again.')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section class="soft-card form-card password-card">
    <h3>{{ t('修改密码', 'Change password') }}</h3>
    <el-form label-position="top" :disabled="saving" @submit.prevent="changePassword">
      <el-form-item :label="t('当前密码', 'Current password')">
        <el-input v-model="form.currentPassword" type="password" autocomplete="current-password" show-password />
      </el-form-item>
      <el-form-item :label="t('新密码', 'New password')">
        <el-input v-model="form.newPassword" type="password" autocomplete="new-password" show-password />
      </el-form-item>
      <el-form-item :label="t('确认新密码', 'Confirm new password')">
        <el-input v-model="form.confirmation" type="password" autocomplete="new-password" show-password />
      </el-form-item>
      <p v-if="error" role="alert">{{ error }}</p>
      <el-button type="primary" native-type="submit" :loading="saving">{{ t('保存新密码', 'Save new password') }}</el-button>
    </el-form>
  </section>
</template>

<style scoped>
.password-card { margin-top: 20px; }
</style>
