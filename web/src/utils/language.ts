import { ref, watchEffect } from 'vue'

type Language = 'zh' | 'en'
const saved = localStorage.getItem('ui-language')
export const language = ref<Language>(saved === 'zh' || saved === 'en'
  ? saved : navigator.language.toLowerCase().startsWith('zh') ? 'zh' : 'en')

watchEffect(() => {
  document.documentElement.lang = language.value === 'zh' ? 'zh-CN' : 'en'
})

export function selectLanguage(value: Language) {
  language.value = value
  localStorage.setItem('ui-language', value)
}

export function t(zh: string, en: string) {
  return language.value === 'zh' ? zh : en
}
