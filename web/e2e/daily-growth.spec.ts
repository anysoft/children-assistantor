import {test,expect} from '@playwright/test'
import type {APIRequestContext} from '@playwright/test'

const backend=process.env.API_TEST_URL||'http://localhost:18080'
interface Session{accessToken:string;refreshToken:string}
async function call<T>(request:APIRequestContext,path:string,token?:string,data?:unknown,method='GET'):Promise<T>{
 const response=await request.fetch(backend+path,{method,headers:token?{Authorization:'Bearer '+token}:{},data})
 expect(response.ok(),await response.text()).toBeTruthy()
 return (await response.json() as {data:T}).data
}
test('Daily autosave, task target, date navigation, settings and real growth chart',async({page,request},info)=>{
 const suffix=Date.now()+'-'+info.project.name
 const session=await call<Session>(request,'/api/v1/auth/register',undefined,{username:'parent-'+suffix,password:'Acceptance-Only-2026!',nickname:'测试家长'},'POST')
 const child=await call<{id:string}>(request,'/api/v1/children',session.accessToken,{name:'验收儿童',gender:'MALE',birthday:'2019-01-01',timezone:'Asia/Shanghai'},'POST')
 expect(typeof child.id).toBe('string')
 const base='/api/v1/children/'+child.id
 const today=await call<{recordDate:string}>(request,base+'/daily-records/today',session.accessToken)
 await call(request,base+'/daily-task-templates',session.accessToken,{taskType:'MILK',title:'牛奶 500ml',targetValue:500,targetUnit:'ml',daysOfWeek:'1,2,3,4,5,6,7',startDate:today.recordDate,enabled:true,reminderEnabled:false},'POST')
 await call(request,base+'/growth-records',session.accessToken,{measurementDate:today.recordDate,heightCm:123.5,weightKg:21.2,measurementSource:'HOME'},'POST')
 await page.addInitScript(({session,id})=>{localStorage.setItem('accessToken',session.accessToken);localStorage.setItem('refreshToken',session.refreshToken);localStorage.setItem('currentChildId',id)},{session,id:child.id})
 const failures:string[]=[]
 page.on('pageerror',error=>failures.push(error.message))
 page.on('response',response=>{if(response.url().includes('/api/')&&response.status()>=400)failures.push(response.status()+' '+response.url())})
 await page.goto('/app/children/'+child.id+'/daily')
 await expect(page.getByRole('heading',{name:'验收儿童 · 每日记录'})).toBeVisible()
 const milk=page.locator('.quick-grid > div').filter({has:page.getByText('牛奶',{exact:true})})
 for(let i=0;i<5;i++)await milk.getByRole('button',{name:'+100',exact:true}).click()
 await expect.poll(async()=> (await call<{milkMl:number}>(request,base+'/daily-records/today',session.accessToken)).milkMl).toBe(500)
 await expect.poll(async()=> (await call<{taskStatus:string}[]>(request,base+'/daily-tasks/today',session.accessToken))[0]?.taskStatus).toBe('COMPLETED')
 await page.reload()
 await expect(milk.getByRole('spinbutton')).toHaveValue('500')
 await page.getByRole('button',{name:'上一天',exact:true}).click()
 await expect(milk.getByText('未记录 ml',{exact:true})).toBeVisible()
 await page.getByRole('button',{name:'今天',exact:true}).click()
 await expect(milk.getByRole('spinbutton')).toHaveValue('500')
 await page.screenshot({path:info.outputPath('daily.png'),fullPage:true})
 await page.goto('/app/children/'+child.id+'/daily-settings')
 await expect(page.getByRole('heading',{name:'每日关注事项'})).toBeVisible()
 await page.getByRole('button',{name:'编辑',exact:true}).click()
 await expect(page.getByRole('dialog')).toBeVisible()
 await page.getByRole('button',{name:'取消',exact:true}).click()
 await page.goto('/app/children/'+child.id+'/timeline')
 await expect(page.getByRole('heading',{name:'记录身高体重'})).toBeVisible()
 await page.getByText('成长',{exact:true}).click()
 await expect(page.getByRole('heading',{name:'记录身高体重'})).toBeVisible()
 await page.goto('/app/children/'+child.id+'/growth')
 await expect(page.locator('.growth-chart canvas')).toBeVisible()
 await expect(page.getByText('参考曲线暂不可用，仍显示实际测量。')).toHaveCount(0)
 await page.screenshot({path:info.outputPath('growth.png'),fullPage:true})
 expect(failures).toEqual([])
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth+2)).toBeTruthy()
})
