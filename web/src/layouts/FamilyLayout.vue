<script setup lang="ts">
import { House, Avatar, TrendCharts, EditPen, Apple, Basketball, Moon, Dish, Notebook, FirstAidKit, Connection, Document, Timer, Calendar, Van, Bell, User } from '@element-plus/icons-vue'
import LanguageSelect from '@/components/LanguageSelect.vue'
import { language, t } from '@/utils/language'
import NotificationBell from'@/components/NotificationBell.vue';import{computed,ref}from'vue';import{useRouter}from'vue-router';import ChildSwitcher from'@/components/ChildSwitcher.vue';import{useChildrenStore}from'@/stores/children';import{useAuthStore}from'@/stores/auth';const open=ref(false),children=useChildrenStore(),auth=useAuthStore(),router=useRouter();const role=computed(()=>children.current?.memberRole);const healthVisible=computed(()=>role.value!=='PICKUP_ONLY');const profileVisible=computed(()=>role.value!=='PICKUP_ONLY');const membersVisible=computed(()=>role.value&&role.value!=='PICKUP_ONLY');const dailyVisible=computed(()=>role.value&&role.value!=='PICKUP_ONLY');const base=computed(()=>children.currentId?`/app/children/${children.currentId}`:'/app');async function logout(){await auth.logout();router.push('/login')}</script>
<template><div class="family-shell"><aside :class="{open}"><div class="brand"><span class="brand-mark">芽</span><b>children-assistantor</b></div><ChildSwitcher/><nav>
  <router-link to="/app"><el-icon aria-hidden="true"><House /></el-icon>{{ t('首页', 'Home') }}</router-link>
  <router-link v-if="profileVisible" :to="`${base}/profile`"><el-icon aria-hidden="true"><Avatar /></el-icon>{{ t('儿童概览', 'Child overview') }}</router-link>
  <router-link v-if="healthVisible" :to="`${base}/growth`"><el-icon aria-hidden="true"><TrendCharts /></el-icon>{{ t('生长发育', 'Growth') }}</router-link>
  <router-link v-if="dailyVisible" :to="`${base}/daily`"><el-icon aria-hidden="true"><EditPen /></el-icon>{{ t('每日记录', 'Daily log') }}</router-link>
  <router-link v-if="healthVisible" :to="`${base}/nutrition`"><el-icon aria-hidden="true"><Apple /></el-icon>{{ t('饮食营养', 'Nutrition') }}</router-link>
  <router-link v-if="healthVisible" :to="`${base}/activity`"><el-icon aria-hidden="true"><Basketball /></el-icon>{{ t('运动与屏幕', 'Activity & screen') }}</router-link>
  <router-link v-if="healthVisible" :to="`${base}/sleep`"><el-icon aria-hidden="true"><Moon /></el-icon>{{ t('睡眠', 'Sleep') }}</router-link>
  <router-link v-if="healthVisible" :to="`${base}/recipes`"><el-icon aria-hidden="true"><Dish /></el-icon>{{ t('家庭菜谱', 'Family recipes') }}</router-link>
  <router-link v-if="healthVisible" :to="`${base}/meal-plan`"><el-icon aria-hidden="true"><Notebook /></el-icon>{{ t('过敏与膳食计划', 'Allergies & meal plans') }}</router-link>
  <router-link v-if="['CHILD_OWNER','CHILD_ADMIN','GUARDIAN'].includes(role||'')" :to="`${base}/preventive-care`"><el-icon aria-hidden="true"><FirstAidKit /></el-icon>{{ t('儿童保健', 'Preventive care') }}</router-link>
  <router-link v-if="['CHILD_OWNER','CHILD_ADMIN','GUARDIAN'].includes(role||'')" :to="`${base}/development`"><el-icon aria-hidden="true"><Connection /></el-icon>{{ t('发展与行为', 'Development & behavior') }}</router-link>
  <router-link v-if="healthVisible" :to="`${base}/reports`"><el-icon aria-hidden="true"><Document /></el-icon>{{ t('报告与档案', 'Reports & records') }}</router-link>
  <router-link :to="`${base}/timeline`"><el-icon aria-hidden="true"><Timer /></el-icon>{{ t('成长时间轴', 'Growth timeline') }}</router-link>
  <router-link :to="`${base}/courses`"><el-icon aria-hidden="true"><Calendar /></el-icon>{{ t('课程表', 'Timetable') }}</router-link>
  <router-link :to="`${base}/pickup`"><el-icon aria-hidden="true"><Van /></el-icon>{{ t('接送管理', 'Pickup plans') }}</router-link>
  <router-link v-if="healthVisible" :to="`${base}/alerts`"><el-icon aria-hidden="true"><Bell /></el-icon>{{ t('告警', 'Alerts') }}</router-link>
  <router-link v-if="membersVisible" :to="`${base}/members`"><el-icon aria-hidden="true"><User /></el-icon>{{ t('家庭成员', 'Family members') }}</router-link>
</nav></aside><main><header><button class="mobile-menu" @click="open=!open">☰</button><div class="header-context"><b>{{children.current?.name||t('我的家庭', 'My family')}}</b><small>{{new Date().toLocaleDateString(language === 'zh' ? 'zh-CN' : 'en',{weekday:'long',month:'long',day:'numeric'})}}</small></div><div class="header-actions"><LanguageSelect/><NotificationBell/><el-dropdown trigger="click" placement="bottom-end"><button type="button" class="account-menu-trigger" :aria-label="t('账号菜单', 'Account menu')" aria-haspopup="menu"><el-avatar>{{auth.user?.nickname?.slice(0,1)}}</el-avatar></button><template #dropdown><el-dropdown-menu><el-dropdown-item @click="router.push('/app/account')">{{ t('账号设置', 'Account settings') }}</el-dropdown-item><el-dropdown-item @click="logout">{{ t('退出登录', 'Sign out') }}</el-dropdown-item></el-dropdown-menu></template></el-dropdown></div></header><section class="page"><router-view/></section></main><nav class="bottom-nav"><router-link to="/app">{{ t('首页', 'Home') }}</router-link><router-link v-if="dailyVisible" :to="`${base}/daily`">{{ t('记录', 'Log') }}</router-link><router-link :to="`${base}/timeline`">{{ t('时间轴', 'Timeline') }}</router-link><router-link :to="`${base}/pickup`">{{ t('接送', 'Pickup') }}</router-link></nav></div></template>
<style scoped>
.header-actions { margin-inline-start: auto; display: flex; align-items: center; gap: 12px; flex-shrink: 0; }
.header-context { min-width: 0; }
.header-context b, .header-context small { overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
@media (max-width: 600px) {
  .family-shell > main > header { padding-inline: 12px; gap: 8px; }
  .header-actions { gap: 6px; }
}
.account-menu-trigger { display: inline-flex; align-items: center; justify-content: center; min-width: 44px; min-height: 44px; padding: 0; border: 0; background: transparent; border-radius: 50%; cursor: pointer; }
.account-menu-trigger:focus-visible { outline: 2px solid currentColor; outline-offset: 2px; }
</style>
