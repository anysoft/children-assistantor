import {api} from './http'

export interface Allergen{id:EntityId;allergenCode:string;nameCn:string;nameEn?:string;category?:string;description?:string;sortOrder?:number;status:string}
export interface Allergy{id:EntityId;allergenId:EntityId;allergyStatus:string;severityLevel:string;diagnosisSource:string;avoidanceLevel:string;medicalNote?:string}
export interface Reaction{id:EntityId;eventAt:string;symptomSummary:string;severityLevel:string}
export interface Plan{id:EntityId;startDate:string;endDate:string;planStatus:string;generationType:string;generationExplanation?:string}
export interface Recipe{id:EntityId;recipeCode:string;nameCn:string;status?:string;ingredientsComplete?:boolean;breakfast?:boolean;mainMeal?:boolean;school?:boolean;home?:boolean;recipeType:string;description?:string;prepMinutes?:number;cookMinutes?:number;difficulty:string;servingCount:number;visibility:string;verified:boolean}
export interface RecipeIngredient {
  ingredientRole?: string
  foodId: EntityId
  amount: number
  unit: 'PIECE' | 'G' | 'ML' | 'SERVING' | 'PREPARED_ML'
  servingId?: EntityId | null
  optional: boolean
  sortOrder: number
  remark?: string
}
export interface RecipeInput extends Omit<Recipe, 'id'> {
  nameEn?: string
  instructions: string
  sourceType?: string
  sourceReference?: string
  ingredients: RecipeIngredient[]
}
export interface RecipeDetail {
  recipe: Omit<RecipeInput, 'ingredients'> & { id: EntityId }
  ingredients: Array<Omit<RecipeIngredient, 'optional'> & { id: EntityId; isOptional: boolean }>
}
export interface Mapping{id:EntityId;foodId:EntityId;allergenId:EntityId;relationType:string;dataSource:string;dataQuality:string;remark?:string}
export interface PlanView{plan:Plan;days:Array<{day:{id:EntityId;planDate:string};nutrition?:Array<{nutrientId:EntityId;plannedAmount:number;targetAmount?:number;coveragePercent:number}>;meals:Array<{meal:{id:EntityId;mealType:string;plannedTime:string;sourceType?:string;locked?:boolean;actualMealId?:EntityId};items:Array<{id:EntityId;foodName?:string;recipeName?:string;plannedGrams?:number;plannedMl?:number;plannedServingAmount:number;locked:boolean}>}>}>}

export const planningApi={
 allergens:()=>api<Allergen[]>({url:'/api/v1/allergens'}),
 recipes:(c:EntityId)=>api<Recipe[]>({url:`/api/v1/children/${c}/recipes`}),
 recipe:(id:EntityId)=>api<RecipeDetail>({url:`/api/v1/recipes/${id}`}),
 saveRecipe:(id:EntityId|undefined,data:RecipeInput)=>api<RecipeDetail>({
   url:id?`/api/v1/recipes/${id}`:'/api/v1/recipes',method:id?'PUT':'POST',data
 }),
 recipeSafety:(c:EntityId,r:EntityId)=>api<{safety:string;issues:Array<{name:string;relation:string;reason:string}>}>({url:`/api/v1/children/${c}/recipes/${r}/allergen-safety`}),
 allergies:(childId:EntityId)=>api<Allergy[]>({url:`/api/v1/children/${childId}/allergies`}),
 addAllergy:(childId:EntityId,data:object)=>api<Allergy>({url:`/api/v1/children/${childId}/allergies`,method:'POST',data}),
 removeAllergy:(childId:EntityId,id:EntityId)=>api<void>({url:`/api/v1/children/${childId}/allergies/${id}`,method:'DELETE'}),
 reactions:(childId:EntityId)=>api<Reaction[]>({url:`/api/v1/children/${childId}/allergy-reactions`}),
 reaction:(childId:EntityId,data:object)=>api<Reaction>({url:`/api/v1/children/${childId}/allergy-reactions`,method:'POST',data}),
 plans:(childId:EntityId)=>api<Plan[]>({url:`/api/v1/children/${childId}/meal-plans`}),
 generate:(childId:EntityId,data:object)=>api<{success:boolean;hardConstraintViolations:string[];warnings:string[];plan?:PlanView}>({url:`/api/v1/children/${childId}/meal-plans/generate`,method:'POST',data}),
 plan:(id:EntityId)=>api<PlanView>({url:`/api/v1/meal-plans/${id}`}),
 confirm:(id:EntityId)=>api<PlanView>({url:`/api/v1/meal-plans/${id}/confirm`,method:'POST'}),
 regenerate:(id:EntityId)=>api<{success:boolean;hardConstraintViolations:string[];plan?:PlanView}>({url:`/api/v1/meal-plans/${id}/regenerate`,method:'POST'}),
 lock:(id:EntityId,value:boolean)=>api<unknown>({url:`/api/v1/meal-plan-items/${id}/${value?'lock':'unlock'}`,method:'POST'}),
 eat:(id:EntityId)=>api<unknown>({url:`/api/v1/meal-plan-meals/${id}/record-as-eaten`,method:'POST'})
}

export const adminPlanningApi={
 allergens:()=>api<Allergen[]>({url:'/api/v1/admin/planning/allergens'}),
 saveAllergen:(id:EntityId|undefined,data:object)=>api<Allergen>({url:id?`/api/v1/admin/planning/allergens/${id}`:'/api/v1/admin/planning/allergens',method:id?'PUT':'POST',data}),
 mappings:(foodId:EntityId)=>api<Mapping[]>({url:`/api/v1/admin/planning/foods/${foodId}/allergens`}),
 saveMapping:(foodId:EntityId,data:object)=>api<Mapping>({url:`/api/v1/admin/planning/foods/${foodId}/allergens`,method:'PUT',data}),
 recipes:()=>api<Recipe[]>({url:'/api/v1/admin/planning/recipes'})
}
