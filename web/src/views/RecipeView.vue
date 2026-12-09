<script setup lang="ts">
import { api } from "@/api/http"
import { useChildrenStore } from '@/stores/children'
import CreateFamilyFood from "@/components/CreateFamilyFood.vue"

import { t as uiText } from '@/utils/language'
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { isAxiosError } from 'axios'
import { nutritionApi, type Food, type FoodDetail } from '@/api/nutrition'
import { planningApi, type Recipe, type RecipeDetail, type RecipeIngredient, type RecipeInput } from '@/api/planning'

const recipeTypes: Record<string, string> = {
  COMBINED_MEAL:'组合餐',VEGETABLE:'蔬菜',FRUIT:'水果',DAIRY:'奶类',BEVERAGE:'饮品',MAIN_DISH: '主菜', SIDE_DISH: '配菜', SOUP: '汤',
  SNACK: '加餐', DESSERT: '甜点', DRINK: '饮品', STAPLE: '主食', OTHER: '其他',
}
const difficulties: Record<string, string> = { EASY: '简单', MEDIUM: '中等', HARD: '进阶' }
const units = computed(() => ({ G: uiText('克','Grams'), ML: uiText('毫升','Milliliters'), PIECE: uiText('个','Pieces'), SERVING: uiText('份','Servings'), PREPARED_ML: uiText('冲调后毫升','Prepared mL') }))
const safetyLabels: Record<string, string> = { SAFE: '未发现冲突', CONFLICT: '存在过敏冲突', UNKNOWN: '过敏信息未知' }
const route = useRoute()
const childId = computed(() => String(route.params.childId))
const children = useChildrenStore()
const canCreateFood = computed(() => ['CHILD_OWNER', 'CHILD_ADMIN', 'GUARDIAN'].includes(
  children.children.find(child => String(child.childId) === childId.value)?.memberRole || ''
))
const meal = ref<'breakfast' | 'mainMeal'>()
const place = ref<'school' | 'home'>()
function labels(r: Recipe) {
  return [r.breakfast && '早餐', r.mainMeal && '午餐/晚餐', r.school && '学校', r.home && '家里'].filter(Boolean).join(' · ')
}
const recipes = ref<Recipe[]>([])
const safety = ref<Record<string, string>>({})
const loading = ref(false)
const error = ref('')
const query = ref('')
type CatalogEntry={recipe:Recipe;classification:{roles:string[];meals:string[]};primaryFoods:string[];allergen:{safety:string}}
const catalog=ref<Record<string,CatalogEntry>>({})
const ingredientFilter=ref('')
const statusFilter=ref('ACTIVE')
const roleFilter=ref<string>()
const safetyFilter=ref<string>()
const cookLimit=ref<number>()
const ingredientRoles: Record<string,string>={PRIMARY:'主要食材',SECONDARY:'次要食材',SEASONING:'调味料',COOKING_OIL:'食用油',GARNISH:'点缀',OTHER:'其他',UNKNOWN:'未知'}
const visibleRecipes = computed(() => {
  const term = query.value.trim().toLowerCase()
  return recipes.value.filter(recipe => (statusFilter.value==='ALL' || recipe.status===statusFilter.value) && (!ingredientFilter.value || catalog.value[recipe.id]?.primaryFoods.some(n=>n.includes(ingredientFilter.value))) && (!roleFilter.value || (catalog.value[recipe.id]?.classification.roles.length?catalog.value[recipe.id].classification.roles.includes(roleFilter.value):recipe.recipeType===roleFilter.value)) && (!safetyFilter.value || safety.value[recipe.id]===safetyFilter.value) && (!cookLimit.value || recipe.cookMinutes!=null && recipe.cookMinutes<=cookLimit.value) && (!meal.value || recipe[meal.value]) && (!place.value || recipe[place.value]) && recipe.nameCn.toLowerCase().includes(term))
})
const detail = ref<RecipeDetail>()
const detailOpen = ref(false)
const detailLoading = ref(false)
const detailError = ref('')
const editingId = ref<EntityId>()
const form = ref<RecipeInput>()
const saving = ref(false)
const saveError = ref('')
const foodOptions = ref<Food[]>([])
const foods = ref<Record<string, FoodDetail>>({})
let listRequest = 0
let foodRequest = 0

function message(error: unknown, fallback: string) {
  return isAxiosError<{ message?: string }>(error) ? error.response?.data?.message || fallback : fallback
}

async function load() {
  const request = ++listRequest
  const child = childId.value
  loading.value = true
  error.value = ''
  recipes.value = []
  safety.value = {}
  try {
    const result=await api<CatalogEntry[]>({url:`/api/v1/children/${child}/recipes/catalog`})
    if(request!==listRequest)return
    recipes.value=result.map(entry=>entry.recipe)
    catalog.value=Object.fromEntries(result.map(entry=>[entry.recipe.id,entry]))
    safety.value=Object.fromEntries(result.map(entry=>[entry.recipe.id,entry.allergen.safety]))
  } catch (cause) {
    if (request === listRequest) error.value = message(cause, '菜谱加载失败')
  } finally {
    if (request === listRequest) loading.value = false
  }
}

const foodQuery = ref('')
async function searchFoods(term: string) {
  foodQuery.value = term
  const request = ++foodRequest
  try {
    const page = await nutritionApi.familyFoods(childId.value, term)
    if (request === foodRequest) foodOptions.value = page.records
  } catch {
    if (request === foodRequest) ElMessage.error('食品目录搜索失败，请重试')
  }
}

async function loadFood(id: EntityId) {
  if (!id || foods.value[id]) return
  try {
    foods.value[id] = await nutritionApi.food(id)
  } catch {
    ElMessage.warning('原料详情暂不可用，可重新选择食品')
  }
}

async function openRecipe(recipe: Recipe) {
  detail.value = undefined
  detailError.value = ''
  detailOpen.value = true
  detailLoading.value = true
  try {
    detail.value = await planningApi.recipe(recipe.id)
    void Promise.all(detail.value.ingredients.map(item => loadFood(item.foodId)))
  } catch (cause) {
    detailError.value = message(cause, '菜谱详情加载失败')
  } finally {
    detailLoading.value = false
  }
}

function ingredient(): RecipeIngredient {
  return { foodId: '', amount: 100, unit: 'G', optional: false, sortOrder: 0 }
}

function startNew() {
  editingId.value = undefined
  saveError.value = ''
  const bytes = crypto.getRandomValues(new Uint8Array(16))
  const code = Array.from(bytes, byte => byte.toString(16).padStart(2, '0')).join('')
  form.value = {
    recipeCode: `family-${code}`, nameCn: '', recipeType: 'MAIN_DISH', instructions: '',
    difficulty: 'EASY', servingCount: 1, visibility: 'PRIVATE', verified: false, ingredients: [ingredient()],
  }
  void searchFoods('')
}

function startEdit() {
  if (!detail.value || detail.value.recipe.visibility !== 'PRIVATE') return
  const { recipe, ingredients } = detail.value
  editingId.value = recipe.id
  saveError.value = ''
  form.value = {
    ...recipe,
    ingredients: [...ingredients].sort((a, b) => a.sortOrder - b.sortOrder).map(item => ({
      foodId: item.foodId, amount: item.amount, unit: item.unit, servingId: item.servingId,
      ingredientRole:item.ingredientRole, optional: item.isOptional, remark: item.remark, sortOrder: item.sortOrder,
    })),
  }
  detailOpen.value = false
  void searchFoods('')
}

function selectCreatedFood(item: RecipeIngredient, detail: FoodDetail) {
  ++foodRequest
  foods.value[detail.food.id] = detail
  foodOptions.value = [detail.food, ...foodOptions.value.filter(f => f.id !== detail.food.id)]
  item.foodId = detail.food.id
  item.unit = 'PIECE'
  item.servingId = null
}
function foodChanged(item: RecipeIngredient) {
  item.servingId = null
  void loadFood(item.foodId)
}

function optionsFor(item: RecipeIngredient) {
  const selected = foods.value[item.foodId]?.food
  if (!selected || foodOptions.value.some(food => food.id === selected.id)) return foodOptions.value
  return [selected, ...foodOptions.value]
}

async function save() {
  const input = form.value
  if (!input || saving.value) return
  saveError.value = ''
  if (!input.nameCn.trim() || !input.instructions.trim()) {
    saveError.value = '请填写菜谱名称和制作步骤'
    return
  }
  if (!(input.servingCount > 0) || !input.ingredients.length || input.ingredients.some(item =>
    !item.foodId || !(item.amount > 0) || (item.unit === 'SERVING' && !item.servingId))) {
    saveError.value = '请填写正数份量，并为每项原料选择食品、用量和适用的份量规格'
    return
  }
  saving.value = true
  try {
    await planningApi.saveRecipe(editingId.value, {
      ...input,
      nameCn: input.nameCn.trim(),
      instructions: input.instructions.trim(),
      ingredients: input.ingredients.map((item, index) => ({
        ...item, sortOrder: index, servingId: item.unit === 'SERVING' ? item.servingId : null,
      })),
    })
    form.value = undefined
    query.value = ''
    ElMessage.success('菜谱已保存')
    await load()
  } catch (cause) {
    saveError.value = message(cause, '保存失败，请检查原料和用量')
  } finally {
    saving.value = false
  }
}

watch(childId, () => {
  ++foodRequest
  foodOptions.value = []
  foods.value = {}
  foodQuery.value = ''
  detailOpen.value = false
  form.value = undefined
  void load()
}, { immediate: true })
</script>

<template>
  <section>
    <div class="title-row">
      <h1 class="page-title">{{ uiText('家庭菜谱', 'Family recipes') }}</h1>
      <el-button type="primary" @click="startNew">新建菜谱</el-button>
    </div>
    <el-alert title="过敏信息未知时，请先核对所有原料。菜谱建议不能替代医生诊断。" type="warning" :closable="false" />
    <div v-if="recipes.length" style="display:flex;gap:12px;flex-wrap:wrap;margin-bottom:12px">
      <el-select v-model="meal" clearable placeholder="全部餐次" aria-label="适用餐次" style="width:160px">
        <el-option label="早餐" value="breakfast"/><el-option label="午餐/晚餐" value="mainMeal"/>
      </el-select>
      <el-input v-model="ingredientFilter" clearable placeholder="主要食材" style="width:150px"/>
      <el-select v-model="statusFilter" style="width:130px"><el-option label="全部状态" value="ALL"/><el-option label="启用" value="ACTIVE"/><el-option label="停用" value="INACTIVE"/></el-select>
      <el-select v-model="roleFilter" clearable placeholder="菜品角色" style="width:140px"><el-option v-for="(label,k) in recipeTypes" :key="k" :label="label" :value="k"/></el-select>
      <el-select v-model="safetyFilter" clearable placeholder="过敏风险" style="width:150px"><el-option v-for="(label,k) in safetyLabels" :key="k" :label="label" :value="k"/></el-select>
      <el-input-number v-model="cookLimit" :min="1" placeholder="烹饪分钟上限"/>
      <el-select v-model="place" clearable placeholder="全部场景" aria-label="适用场景" style="width:160px">
        <el-option label="学校" value="school"/><el-option label="家里" value="home"/>
      </el-select>
    </div>
    <p v-if="recipes.length">早餐 {{recipes.filter(r=>r.breakfast).length}} · 主菜 {{recipes.filter(r=>r.recipeType==='MAIN_DISH').length}} · 配菜 {{recipes.filter(r=>r.recipeType==='SIDE_DISH').length}} · 汤 {{recipes.filter(r=>r.recipeType==='SOUP').length}}</p>
    <el-input v-if="recipes.length" v-model="query" class="search" aria-label="搜索菜谱" placeholder="按名称搜索菜谱" clearable />
    <el-alert v-if="error" :title="error" type="error" :closable="false">
      <el-button link @click="load">{{ uiText('重试', 'Retry') }}</el-button>
    </el-alert>
    <div v-else v-loading="loading" class="cards">
      <el-empty v-if="!loading && !visibleRecipes.length" :description="query ? '没有匹配的菜谱' : '暂无系统或家庭菜谱'">
        <el-button v-if="!query" type="primary" @click="startNew">创建第一份菜谱</el-button>
      </el-empty>
      <article v-for="recipe in visibleRecipes" :key="recipe.id" class="soft-card">
        <div class="title-row">
          <h2>{{ recipe.nameCn }}</h2>
          <el-tag :type="safety[recipe.id] === 'SAFE' ? 'success' : safety[recipe.id] === 'CONFLICT' ? 'danger' : 'warning'">
            {{ safetyLabels[safety[recipe.id]] || '检查中' }}
          </el-tag>
        </div>
        <p v-if="labels(recipe)">{{ labels(recipe) }}</p>
        <p>{{ recipeTypes[recipe.recipeType] }} · {{ difficulties[recipe.difficulty] }} · {{ recipe.servingCount }} 份</p>
        <p>{{ recipe.visibility === 'SYSTEM' ? (recipe.verified ? '系统已核验' : '系统菜谱 · 未核验') : '我的菜谱' }}</p>
        <p v-if="recipe.description">{{ recipe.description }}</p>
        <el-button @click="openRecipe(recipe)">查看详情</el-button>
      </article>
    </div>

    <el-dialog v-model="detailOpen" :title="detail?.recipe.nameCn || '菜谱详情'" width="min(640px, 94vw)">
      <div v-loading="detailLoading" class="detail">
        <el-alert v-if="detailError" :title="detailError" type="error" :closable="false" />
        <template v-if="detail">
          <p>准备 {{ detail.recipe.prepMinutes ?? '—' }} 分钟 · 烹饪 {{ detail.recipe.cookMinutes ?? '—' }} 分钟</p>
          <h3>{{ uiText('原料', 'Ingredients') }}</h3>
          <ul>
            <li v-for="item in detail.ingredients" :key="item.id">
              {{ foods[item.foodId]?.food.nameCn || '食品 ' + item.foodId }} · {{ item.amount }} {{ units[item.unit] }}
              {{ item.isOptional ? '（可选）' : '' }} {{ item.remark }}
            </li>
          </ul>
          <h3>{{ uiText('制作步骤', 'Instructions') }}</h3>
          <p class="instructions">{{ detail.recipe.instructions }}</p>
          <el-button v-if="detail.recipe.visibility === 'PRIVATE'" type="primary" @click="startEdit">编辑菜谱</el-button>
        </template>
      </div>
    </el-dialog>

    <el-dialog :model-value="!!form" :title="editingId ? '编辑菜谱' : '新建菜谱'" width="min(760px, 94vw)"
      :close-on-click-modal="false" :show-close="!saving" :close-on-press-escape="!saving"
      @update:model-value="open => { if (!open && !saving) form = undefined }">
      <el-form v-if="form" label-position="top" :disabled="saving" @submit.prevent="save">
        <el-form-item label="菜谱名称" required><el-input v-model="form.nameCn" maxlength="500" /></el-form-item>
        <div class="fields">
          <el-form-item label="适用餐次">
            <el-checkbox v-model="form.breakfast">早餐</el-checkbox>
            <el-checkbox v-model="form.mainMeal">午餐/晚餐</el-checkbox>
          </el-form-item>
          <el-form-item label="适用场景">
            <el-checkbox v-model="form.school">学校</el-checkbox>
            <el-checkbox v-model="form.home">家里</el-checkbox>
          </el-form-item>
          <el-form-item label="菜品类型"><el-select v-model="form.recipeType"><el-option v-for="(name, key) in recipeTypes" :key="key" :label="name" :value="key" /></el-select></el-form-item>
          <el-form-item label="难度"><el-select v-model="form.difficulty"><el-option v-for="(name, key) in difficulties" :key="key" :label="name" :value="key" /></el-select></el-form-item>
          <el-form-item label="成品份数"><el-input-number v-model="form.servingCount" :min="0.000001" /></el-form-item>
          <el-form-item label="准备时间（分钟）"><el-input-number v-model="form.prepMinutes" :min="0" :precision="0" /></el-form-item>
          <el-form-item label="烹饪时间（分钟）"><el-input-number v-model="form.cookMinutes" :min="0" :precision="0" /></el-form-item>
        </div>
        <el-form-item label="简介"><el-input v-model="form.description" type="textarea" maxlength="5000" /></el-form-item>
        <el-form-item :label="uiText('制作步骤', 'Instructions')" required><el-input v-model="form.instructions" type="textarea" :rows="4" maxlength="10000" /></el-form-item>
        <h3>{{ uiText('原料', 'Ingredients') }}</h3><el-checkbox v-model="form.ingredientsComplete">{{uiText('已核实全部原料（含调味料）','All ingredients, including seasonings, have been checked')}}</el-checkbox><el-select v-model="form.status" placeholder="启用状态"><el-option value="ACTIVE" label="启用"/><el-option value="INACTIVE" label="停用"/></el-select>
        <fieldset v-for="(item, index) in form.ingredients" :key="index" class="ingredient">
          <legend>原料 {{ index + 1 }}</legend>
          <el-form-item :label="uiText('食品', 'Foods')" required>
            <el-select v-model="item.foodId" filterable remote :remote-method="searchFoods" placeholder="搜索食品目录" @change="foodChanged(item)">
              <el-option v-for="food in optionsFor(item)" :key="food.id" :value="food.id" :label="food.nameCn + (food.brandName ? ' · ' + food.brandName : '')" />
            </el-select><CreateFamilyFood v-if="canCreateFood" :child-id="childId" :query="foodQuery" @created="food => selectCreatedFood(item, food)" />
          </el-form-item>
          <div class="fields">
            <el-form-item label="用量" required><el-input-number v-model="item.amount" :min="0.000001" /></el-form-item>
            <el-form-item label="单位"><el-select v-model="item.unit"><el-option v-for="(label, unit) in units" :key="unit" :label="label" :value="unit" /></el-select></el-form-item>
            <el-form-item v-if="item.unit === 'SERVING'" label="食品份量规格" required>
              <el-select v-model="item.servingId" placeholder="选择规格">
                <el-option v-for="part in foods[item.foodId]?.servings || []" :key="part.id" :label="part.servingName" :value="part.id" />
              </el-select>
            </el-form-item>
          </div>
          <el-form-item :label="uiText('备注', 'Notes')"><el-input v-model="item.remark" maxlength="1000" /></el-form-item>
          <el-form-item label="原料角色"><el-select v-model="item.ingredientRole" placeholder="未知"><el-option v-for="(label,k) in ingredientRoles" :key="k" :value="k" :label="label"/></el-select></el-form-item>
          <el-checkbox v-model="item.optional">可选原料</el-checkbox>
          <el-button type="danger" link :disabled="form.ingredients.length < 2" @click="form.ingredients.splice(index, 1)">移除原料</el-button>
        </fieldset>
        <el-button :disabled="form.ingredients.length >= 100" @click="form.ingredients.push(ingredient())">添加原料</el-button>
        <el-alert v-if="saveError" :title="saveError" type="error" :closable="false" />
        <div class="actions">
          <el-button @click="form = undefined">{{ uiText('取消', 'Cancel') }}</el-button>
          <el-button type="primary" native-type="submit" :loading="saving">保存菜谱</el-button>
        </div>
      </el-form>
    </el-dialog>
  </section>
</template>

<style scoped>
.cards { display: grid; gap: 1rem; margin-top: 1rem; min-height: 8rem; }
.search { max-width: 22rem; margin-top: 1rem; }
.detail { min-height: 5rem; }
.instructions { white-space: pre-wrap; overflow-wrap: anywhere; }
.fields { display: grid; grid-template-columns: repeat(auto-fit, minmax(145px, 1fr)); gap: 0 .75rem; }
.ingredient { margin: 0 0 1rem; min-width: 0; border: 1px solid #dbe4dd; border-radius: 8px; }
.actions { display: flex; justify-content: flex-end; margin-top: 1rem; }
</style>
