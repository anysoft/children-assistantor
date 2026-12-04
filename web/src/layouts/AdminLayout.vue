<script setup lang="ts">
import { DataBoard, User, Avatar, Connection, FirstAidKit, Guide, Document, Bell, Message, TrendCharts, Notebook, Basketball, Tickets, Monitor, Collection, Moon, Apple, Dish, Stamp, Key, Clock, Finished, Setting } from '@element-plus/icons-vue'
import LanguageSelect from '@/components/LanguageSelect.vue'
import { t } from '@/utils/language'
import{useAuthStore}from'@/stores/auth';import{useRouter}from'vue-router';const auth=useAuthStore(),router=useRouter();async function logout(){await auth.logout();router.push('/login')}</script>
<template><div class="admin-shell"><aside><div class="admin-brand"><b>children-assistantor</b><span>{{ t('管理控制台', 'Admin console') }}</span></div><nav>
  <router-link to="/admin"><el-icon aria-hidden="true"><DataBoard /></el-icon>{{ t('数据概览', 'Overview') }}</router-link>
  <router-link to="/admin/users"><el-icon aria-hidden="true"><User /></el-icon>{{ t('用户管理', 'Users') }}</router-link>
  <router-link to="/admin/children"><el-icon aria-hidden="true"><Avatar /></el-icon>{{ t('儿童管理', 'Children') }}</router-link>
  <router-link to="/admin/members"><el-icon aria-hidden="true"><Connection /></el-icon>{{ t('儿童成员关系', 'Child memberships') }}</router-link>
  <router-link to="/admin/preventive-care"><el-icon aria-hidden="true"><FirstAidKit /></el-icon>{{ t('儿童保健管理', 'Preventive care') }}</router-link>
  <router-link to="/admin/development"><el-icon aria-hidden="true"><Guide /></el-icon>{{ t('发展与行为管理', 'Development & behavior') }}</router-link>
  <router-link to="/admin/reports"><el-icon aria-hidden="true"><Document /></el-icon>{{ t('报告管理', 'Reports') }}</router-link>
  <router-link to="/admin/notifications"><el-icon aria-hidden="true"><Bell /></el-icon>{{ t('通知投递管理', 'Notification delivery') }}</router-link>
  <router-link to="/admin/notification-templates"><el-icon aria-hidden="true"><Message /></el-icon>{{ t('通知模板', 'Notification templates') }}</router-link>
  <router-link to="/admin/growth-records"><el-icon aria-hidden="true"><TrendCharts /></el-icon>{{ t('生长记录查询', 'Growth records') }}</router-link>
  <router-link to="/admin/daily-records"><el-icon aria-hidden="true"><Notebook /></el-icon>{{ t('每日记录查询', 'Daily records') }}</router-link>
  <router-link to="/admin/activity-types"><el-icon aria-hidden="true"><Basketball /></el-icon>{{ t('活动类型', 'Activity types') }}</router-link>
  <router-link to="/admin/activity-records"><el-icon aria-hidden="true"><Tickets /></el-icon>{{ t('活动记录查询', 'Activity records') }}</router-link>
  <router-link to="/admin/screen-records"><el-icon aria-hidden="true"><Monitor /></el-icon>{{ t('屏幕记录查询', 'Screen records') }}</router-link>
  <router-link to="/admin/activity-references"><el-icon aria-hidden="true"><Collection /></el-icon>{{ t('活动参考标准', 'Activity standards') }}</router-link>
  <router-link to="/admin/sleep-records"><el-icon aria-hidden="true"><Moon /></el-icon>{{ t('睡眠记录查询', 'Sleep records') }}</router-link>
  <router-link to="/admin/nutrition"><el-icon aria-hidden="true"><Apple /></el-icon>{{ t('营养数据库', 'Nutrition catalog') }}</router-link>
  <router-link to="/admin/planning"><el-icon aria-hidden="true"><Dish /></el-icon>{{ t('过敏原与菜谱', 'Allergens & recipes') }}</router-link>
  <router-link to="/admin/roles"><el-icon aria-hidden="true"><Stamp /></el-icon>{{ t('系统角色', 'Roles') }}</router-link>
  <router-link to="/admin/permissions"><el-icon aria-hidden="true"><Key /></el-icon>{{ t('系统权限', 'Permissions') }}</router-link>
  <router-link to="/admin/login-logs"><el-icon aria-hidden="true"><Clock /></el-icon>{{ t('登录记录', 'Sign-in history') }}</router-link>
  <router-link to="/admin/audit"><el-icon aria-hidden="true"><Finished /></el-icon>{{ t('审计日志', 'Audit log') }}</router-link>
  <router-link to="/admin/system"><el-icon aria-hidden="true"><Setting /></el-icon>{{ t('系统信息', 'System information') }}</router-link>
</nav><button @click="router.push('/app')">{{ t('返回家庭端', 'Family workspace') }}</button></aside><main><header><strong>{{ t('系统管理', 'Administration') }}</strong><span>{{auth.user?.nickname}}</span><LanguageSelect/><button @click="logout">{{ t('退出', 'Sign out') }}</button></header><section class="admin-page"><router-view/></section></main></div></template>
