<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { nutritionApi, type FoodDetail } from '@/api/nutrition'
import { t } from '@/utils/language'
const props = defineProps<{ childId: EntityId; query: string }>()
const emit = defineEmits<{ created: [food: FoodDetail] }>()
const open = ref(false), busy = ref(false), name = ref(''), grams = ref<number>()
function start() {
  name.value = props.query.trim()
  grams.value = undefined
  open.value = true
}
async function save() {
  if (!name.value.trim() || !grams.value || grams.value <= 0 || busy.value) return
  const child = props.childId
  busy.value = true
  try {
    const food = await nutritionApi.createFamilyFood(child, name.value.trim(), grams.value)
    if (child === props.childId) emit('created', food)
    open.value = false
  } catch { ElMessage.error(t('食品保存失败，请重试', 'Could not save food. Please try again.')) }
  finally { busy.value = false }
}
</script>
<template>
  <el-button link type="primary" @click="start">{{ t('新增食品', 'Create food') }}</el-button>
  <el-dialog v-model="open" append-to-body :title="t('新增家庭食品', 'Create family food')" width="min(420px,94vw)" :show-close="!busy" :close-on-click-modal="!busy" :close-on-press-escape="!busy">
    <el-form label-position="top" :disabled="busy" @submit.prevent="save">
      <el-form-item required :label="t('食品名称', 'Food name')"><el-input v-model="name" maxlength="200" /></el-form-item>
      <el-form-item required :label="t('每个多少克', 'Grams per piece')"><el-input-number v-model="grams" :min="0.000001" /></el-form-item>
      <el-button @click="open=false">{{ t('取消','Cancel') }}</el-button>
      <el-button type="primary" native-type="submit" :loading="busy" :disabled="!name.trim() || !grams">{{ t('保存并选中','Save and select') }}</el-button>
    </el-form>
  </el-dialog>
</template>
