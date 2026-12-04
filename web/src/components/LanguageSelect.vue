<script setup lang="ts">
import { language, selectLanguage, t } from '@/utils/language'

function change(event: Event) {
  selectLanguage((event.target as HTMLSelectElement).value === 'zh' ? 'zh' : 'en')
}
</script>

<template>
  <select :value="language" :aria-label="t('界面语言', 'Interface language')" @change="change">
    <option value="zh">中文</option>
    <option value="en">English</option>
  </select>
</template>
