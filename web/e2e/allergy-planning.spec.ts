import {test,expect} from '@playwright/test'
import type {APIRequestContext} from '@playwright/test'
import {seedCatalog} from './catalog-fixture'

const backend=process.env.API_TEST_URL||'http://localhost:18080'
interface Session{accessToken:string;refreshToken:string}

async function call<T>(request:APIRequestContext,path:string,token?:string,data?:unknown,method='GET'):Promise<T>{
 const response=await request.fetch(backend+path,{method,headers:token?{Authorization:'Bearer '+token}:{},data})
 expect(response.ok(),await response.text()).toBeTruthy()
 return (await response.json() as {data:T}).data
}

test('Allergy safety copy, deterministic plan, locking and plan-to-actual',async({page,request},info)=>{
 await seedCatalog(request,backend)
 const suffix=Date.now()+'-'+info.project.name
 const session=await call<Session>(request,'/api/v1/auth/register',undefined,{username:'planning-parent-'+suffix,password:'Acceptance-Only-2026!',nickname:'计划验收家长'},'POST')
 const child=await call<{id:string}>(request,'/api/v1/children',session.accessToken,{name:'计划验收儿童',gender:'FEMALE',birthday:'2019-01-01',timezone:'Asia/Shanghai'},'POST')
 const base='/api/v1/children/'+child.id
 await page.addInitScript(({auth,id})=>{
  localStorage.setItem('accessToken',auth.accessToken)
  localStorage.setItem('refreshToken',auth.refreshToken)
  localStorage.setItem('currentChildId',id)
 },{auth:session,id:child.id})
 const failures:string[]=[]
 page.on('pageerror',error=>failures.push(error.message))
 page.on('response',response=>{if(response.url().includes('/api/')&&response.status()>=400)failures.push(response.status()+' '+response.url())})

 await page.goto('/app/children/'+child.id+'/meal-plan')
 await expect(page.getByRole('heading',{name:'过敏与膳食计划'})).toBeVisible()
 await expect(page.getByText(/不诊断过敏/)).toBeVisible()
 const generated=page.waitForResponse(r=>r.url().includes('/meal-plans/generate')&&r.request().method()==='POST')
 await page.getByRole('button',{name:'生成未来 7 天'}).click()
 expect((await generated).ok()).toBeTruthy()
 await expect(page.locator('.plan-days > section')).toHaveCount(7)
 await expect(page.getByText(/GENERATED/)).toBeVisible()
 await page.getByRole('button',{name:'锁定',exact:true}).first().click()
 await expect(page.getByRole('button',{name:'解锁',exact:true}).first()).toBeVisible()
 await page.getByRole('button',{name:'确认计划'}).click()
 await expect(page.getByText(/ACTIVE/)).toBeVisible()
 await page.getByRole('button',{name:'按计划记录实际摄入'}).first().click()
 await expect(page.getByText('已按计划创建实际饮食记录')).toBeVisible()
 const today=(await call<{date:string}>(request,base+'/nutrition/today',session.accessToken)).date
 const actual=await call<unknown[]>(request,base+'/meals?date='+today,session.accessToken)
 expect(actual.length).toBeGreaterThan(0)
 await page.screenshot({path:info.outputPath('allergy-planning.png'),fullPage:true})
 expect(failures).toEqual([])
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth+2)).toBeTruthy()
})
