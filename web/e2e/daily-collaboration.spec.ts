import {test,expect} from '@playwright/test'
import type {APIRequestContext} from '@playwright/test'

const backend=process.env.API_TEST_URL||'http://localhost:18080'
async function call<T>(request:APIRequestContext,path:string,token?:string,data?:unknown,method='GET'):Promise<T>{
 const response=await request.fetch(backend+path,{method,headers:token?{Authorization:'Bearer '+token}:{},data})
 expect(response.ok(),await response.text()).toBeTruthy()
 return (await response.json()).data as T
}
interface Session{accessToken:string;refreshToken:string;user:{username:string}}

test('Daily settings persist, parents preserve each other’s fields, and five-day samples reach dashboard',async({page,request},info)=>{
 const suffix=Date.now()+'-'+info.project.name
 const register=(name:string)=>call<Session>(request,'/api/v1/auth/register',undefined,{username:name+suffix,password:'Acceptance-Only-2026!',nickname:name},'POST')
 const father=await register('daily-father-'),mother=await register('daily-mother-')
 const child=await call<{id:string}>(request,'/api/v1/children',father.accessToken,{name:'协作儿童',gender:'FEMALE',birthday:'2020-01-01',timezone:'Asia/Shanghai'},'POST')
 const base='/api/v1/children/'+child.id
 const invitation=await call<{inviteUrl:string}>(request,base+'/members/invitations',father.accessToken,{invitee:mother.user.username,relationType:'MOTHER',memberRole:'GUARDIAN',expiresInHours:24},'POST')
 await call(request,'/api/v1/member-invitations/'+invitation.inviteUrl.replace(/^.*\/invite\//,'')+'/accept',mother.accessToken,{},'POST')
 const today=(await call<{recordDate:string}>(request,base+'/daily-records/today',father.accessToken)).recordDate
 await call(request,base+'/daily-records/'+today,father.accessToken,{milkMl:500,exerciseMinutes:30},'PATCH')
 await call(request,base+'/daily-records/'+today,mother.accessToken,{dinnerStatus:'NORMAL'},'PATCH')
 for(let i=0;i<5;i++){
  const date=new Date(today+'T00:00:00Z');date.setUTCDate(date.getUTCDate()-i)
  await call(request,base+'/daily-records/'+date.toISOString().slice(0,10),father.accessToken,{sleepMinutes:540},'PATCH')
 }
 await page.addInitScript(({father,id})=>{localStorage.setItem('accessToken',father.accessToken);localStorage.setItem('refreshToken',father.refreshToken);localStorage.setItem('currentChildId',id)},{father,id:child.id})
 const errors:string[]=[];page.on('pageerror',e=>errors.push(e.message))
 await page.goto('/app/children/'+child.id+'/daily-settings')
 await expect(page.getByRole('heading',{name:'每日关注事项'})).toBeVisible()
 const override=page.getByPlaceholder('如 Asia/Shanghai，可留空')
 await override.fill('UTC');await page.getByRole('button',{name:'保存设置',exact:true}).click()
 await expect.poll(async()=>(await call<{timezoneOverride?:string}>(request,base+'/daily-settings',father.accessToken)).timezoneOverride).toBe('UTC')
 await override.fill('');await page.getByRole('button',{name:'保存设置',exact:true}).click()
 await expect.poll(async()=>(await call<{timezoneOverride?:string}>(request,base+'/daily-settings',father.accessToken)).timezoneOverride??null).toBeNull()
 await page.reload();await expect(override).toHaveValue('')
 await page.getByRole('button',{name:'添加任务',exact:true}).click()
 const dialog=page.getByRole('dialog')
 await dialog.locator('.el-form-item').filter({hasText:'名称'}).getByRole('textbox').fill('户外关注')
 await dialog.locator('.el-form-item').filter({hasText:'类型'}).locator('.el-select__wrapper').click()
 await page.getByRole('option',{name:'户外',exact:true}).click()
 await dialog.locator('.el-form-item').filter({hasText:'目标'}).getByRole('spinbutton').fill('60')
 await dialog.locator('.el-form-item').filter({hasText:'单位'}).getByRole('textbox').fill('分钟')
 await dialog.getByRole('button',{name:'保存',exact:true}).click();await expect(dialog).not.toBeVisible()
 await page.goto('/app/children/'+child.id+'/daily')
 await expect(page.locator('.week-card')).toContainText('5天样本')
 await expect(page.locator('.week-card')).toContainText('9小时0分')
 const milk=page.locator('.quick-grid > div').filter({has:page.getByText('牛奶',{exact:true})})
 await expect(milk.getByRole('spinbutton')).toHaveValue('500')
 const outdoor=page.locator('.quick-grid > div').filter({has:page.getByText('户外',{exact:true})})
 await outdoor.getByRole('button',{name:'+60',exact:true}).click()
 const task=page.locator('.task-row').filter({hasText:'户外关注'})
 await expect(task.getByRole('checkbox')).toBeChecked()
 await task.getByRole('button',{name:'跳过',exact:true}).click()
 await expect(task).toContainText('已跳过')
 const stored=await call<{milkMl:number;exerciseMinutes:number;dinnerStatus:string}>(request,base+'/daily-records/'+today,father.accessToken)
 expect(stored).toMatchObject({milkMl:500,exerciseMinutes:30,dinnerStatus:'NORMAL'})
 await page.goto('/app')
 await expect(page.getByText('今日健康 · '+today,{exact:true})).toBeVisible()
 const professionalSleep=page.locator('section.soft-card').filter({has:page.getByRole('heading',{name:/专业睡眠/})})
 await expect(professionalSleep).toBeVisible()
 await expect(professionalSleep.getByText('未记录',{exact:true})).toHaveCount(3)
 await expect(professionalSleep.getByText('9小时0分',{exact:true})).toHaveCount(0)
 expect(errors).toEqual([])
})
