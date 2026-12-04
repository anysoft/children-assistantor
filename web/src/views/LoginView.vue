<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { isAxiosError } from 'axios'
import { useAuthStore } from '@/stores/auth'

const mode = ref<'login' | 'register'>('login')
const loading = ref(false)
const form = reactive({ username: '', password: '', nickname: '' })
const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

async function submit() {
  if (loading.value) return
  loading.value = true
  try {
    if (mode.value === 'register') {
      await auth.register(form)
      form.password = ''
      mode.value = 'login'
      ElMessage.success('账号创建成功，请登录')
      return
    }

    await auth.login(form.username, form.password)
    const redirect = route.query.redirect
    const target = typeof redirect === 'string' && redirect.startsWith('/') &&
      !redirect.startsWith('//') && !redirect.includes('\\') &&
      router.resolve(redirect).path !== '/login' ? redirect : '/app'
    await router.replace(target)
    ElMessage.success('欢迎回来')
  } catch (error) {
    const message = isAxiosError<{ message?: string }>(error) ? error.response?.data?.message : undefined
    ElMessage.error(message || '操作失败，请检查账号信息')
  } finally {
    loading.value = false
  }
}
</script>
<template><div class="login-page"><section class="login-story"><div class="story-mark">芽</div><h1>陪伴成长，井然有序</h1><p>把课程、接送、提醒与家人协作放在同一个温暖空间。</p><div class="growth-art"><span>课程</span><span>接送</span><span>家人</span></div></section><section class="login-panel"><div class="login-card"><h2>{{mode==='login'?'登录 children-assistantor':'创建家庭账号'}}</h2><p>{{mode==='login'?'继续管理孩子今天的安排':'从创建第一个儿童档案开始'}}</p><el-form label-position="top" @submit.prevent="submit"><el-form-item v-if="mode==='register'" label="昵称"><el-input v-model="form.nickname" size="large" placeholder="怎么称呼你"/></el-form-item><el-form-item label="用户名"><el-input v-model="form.username" size="large" autocomplete="username"/></el-form-item><el-form-item label="密码"><el-input v-model="form.password" size="large" type="password" show-password :autocomplete="mode==='login'?'current-password':'new-password'"/></el-form-item><el-button type="primary" size="large" :loading="loading" class="submit" native-type="submit">{{mode==='login'?'登录':'注册'}}</el-button></el-form><button class="mode" :disabled="loading" @click="mode=mode==='login'?'register':'login'">{{mode==='login'?'还没有账号？立即注册':'已有账号？返回登录'}}</button></div></section></div></template>
<style scoped>.login-page{min-height:100vh;display:grid;grid-template-columns:1.05fr 1fr;background:white}.login-story{background:linear-gradient(145deg,#277d55,#53b985);color:white;padding:10vh 9vw;position:relative;overflow:hidden}.story-mark{width:54px;height:54px;border-radius:18px;background:#fff2;display:grid;place-items:center;font-size:28px}.login-story h1{font-size:48px;max-width:440px;margin:70px 0 20px}.login-story p{font-size:18px;line-height:1.8;max-width:430px;opacity:.85}.growth-art{display:flex;gap:15px;margin-top:80px}.growth-art span{background:#fff2;padding:14px 20px;border-radius:30px}.login-panel{display:grid;place-items:center;padding:30px}.login-card{width:min(420px,100%)}.login-card h2{font-size:29px;margin:0}.login-card>p{color:#849089;margin:10px 0 35px}.submit{width:100%;background:#318f61;border-color:#318f61}.mode{display:block;margin:25px auto;border:0;background:none;color:#318f61;cursor:pointer}@media(max-width:760px){.login-page{grid-template-columns:1fr}.login-story{display:none}}</style>
