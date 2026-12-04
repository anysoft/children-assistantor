<script setup lang="ts">
import en from 'element-plus/es/locale/lang/en'
import zh from 'element-plus/es/locale/lang/zh-cn'
import { language } from '@/utils/language'
</script>

<template>
  <el-config-provider :locale="language === 'zh' ? zh : en">
    <router-view />
  </el-config-provider>
</template>
