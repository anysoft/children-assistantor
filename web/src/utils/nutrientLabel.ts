import { language } from './language'

const englishNames: Record<string, string> = {
  ENERGY_KCAL: 'Energy', PROTEIN_G: 'Protein', FAT_G: 'Fat', CARBOHYDRATE_G: 'Carbohydrate',
  DIETARY_FIBER_G: 'Dietary fiber', TOTAL_SUGAR_G: 'Total sugar', ADDED_SUGAR_G: 'Added sugar',
  CALCIUM_MG: 'Calcium', IRON_MG: 'Iron', ZINC_MG: 'Zinc', IODINE_UG: 'Iodine',
  MAGNESIUM_MG: 'Magnesium', PHOSPHORUS_MG: 'Phosphorus', POTASSIUM_MG: 'Potassium',
  SODIUM_MG: 'Sodium', SELENIUM_UG: 'Selenium',
  VITAMIN_A_UG_RAE: 'Vitamin A', VITAMIN_D_UG: 'Vitamin D', VITAMIN_E_MG: 'Vitamin E',
  VITAMIN_K_UG: 'Vitamin K', VITAMIN_B1_MG: 'Vitamin B1', VITAMIN_B2_MG: 'Vitamin B2',
  VITAMIN_B6_MG: 'Vitamin B6', VITAMIN_B12_UG: 'Vitamin B12', FOLATE_UG: 'Folate',
  VITAMIN_C_MG: 'Vitamin C', DHA_MG: 'DHA', EPA_MG: 'EPA',
}

export function nutrientLabel(code: string, sourceName: string) {
  return language.value === 'en' ? englishNames[code] ?? sourceName : sourceName
}
