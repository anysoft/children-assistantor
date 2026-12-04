import {expect, type APIRequestContext} from '@playwright/test'

// Explicit synthetic fixtures: a fresh schema intentionally contains no product data.
export async function seedCatalog(request: APIRequestContext, backend: string) {
  const login = await request.post(backend+'/api/v1/auth/login', {data: {
    username: process.env.E2E_ADMIN_USERNAME, password: process.env.E2E_ADMIN_PASSWORD
  }})
  expect(login.ok(), 'An isolated E2E administrator is required to create synthetic catalog fixtures').toBeTruthy()
  const headers = {Authorization: 'Bearer '+(await login.json()).data.accessToken}
  const name = '合成验收牛奶-'+Date.now()
  const created = await request.post(backend+'/api/v1/admin/nutrition/foods', {headers, data: {
    foodCode: 'E2E-'+Date.now(), nameCn: name, foodCategory: 'MILK', foodType: 'MILK',
    defaultBasisType: 'PER_100_ML', defaultBasisAmount: 100, ediblePortionPercent: 100,
    dataSource: 'Synthetic E2E fixture, not a real product label', dataSourceVersion: 'test',
    versionLabel: 'test', verified: true, status: 'ACTIVE', nutrients: [], servings: [], preparations: []
  }})
  expect(created.ok(), await created.text()).toBeTruthy()
  const food = (await created.json()).data.food
  const definitions = await request.get(backend+'/api/v1/allergens', {headers})
  for (const allergen of (await definitions.json()).data) {
    const mapped = await request.put(backend+`/api/v1/admin/planning/foods/${food.id}/allergens`, {headers, data: {
      allergenId: allergen.id, relationType: allergen.allergenCode==='MILK'?'CONTAINS':'FREE_FROM',
      dataSource: 'Synthetic E2E fixture only', dataQuality: 'OFFICIAL_LABEL'
    }})
    expect(mapped.ok(), await mapped.text()).toBeTruthy()
  }
  const supplement = await request.post(backend+'/api/v1/admin/nutrition/supplements', {headers, data: {
    productName: '合成验收钙剂', productType: 'CALCIUM', servingDescription: '1袋', versionLabel: 'test',
    dataSource: 'Synthetic E2E fixture only', status: 'ACTIVE', nutrients: []
  }})
  expect(supplement.ok(), await supplement.text()).toBeTruthy()
  return {name}
}
