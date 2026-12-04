import {test,expect} from '@playwright/test'
import type {APIRequestContext,Page} from '@playwright/test'
const backend=process.env.API_TEST_URL||'http://localhost:18080'
interface Session{accessToken:string;refreshToken:string;user:{username:string}}
interface Day{childLocalDate:string;summary?:{screenMinutes?:number;educationalScreenMinutes?:number;exerciseMinutes?:number};screenSessions:{id:string;durationMinutes:number;dataQuality:string;reportedZero:boolean}[]}
async function call<T>(request:APIRequestContext,path:string,token?:string,data?:unknown,method='GET'):Promise<T>{
 const response=await request.fetch(backend+path,{method,headers:token?{Authorization:'Bearer '+token}:{},data})
 expect(response.ok(),await response.text()).toBeTruthy();return (await response.json()).data as T
}
async function login(page:Page,session:Session,id:string){await page.addInitScript(({session,id})=>{localStorage.setItem('accessToken',session.accessToken);localStorage.setItem('refreshToken',session.refreshToken);localStorage.setItem('currentChildId',id)},{session,id})}

test('Precise overlapping screens, deletion and explicit zero preserve distinct observation semantics',async({page,request},info)=>{
 test.setTimeout(90000)
 const session=await call<Session>(request,'/api/v1/auth/register',undefined,{username:'screen-life-'+Date.now()+'-'+info.project.name,password:'Acceptance-Only-2026!',nickname:'屏幕家长'},'POST')
 const child=await call<{id:string}>(request,'/api/v1/children',session.accessToken,{name:'屏幕验收',gender:'FEMALE',birthday:'2019-01-01',timezone:'Asia/Shanghai'},'POST'),base='/api/v1/children/'+child.id
 const today=(await call<Day>(request,base+'/activity/today',session.accessToken)).childLocalDate
 const d=new Date(today+'T12:00:00Z');d.setUTCDate(d.getUTCDate()-1);const date=d.toISOString().slice(0,10)
 await login(page,session,child.id)
 await page.goto('/app/children/'+child.id+'/activity')
 await page.getByRole('button',{name:'+ 屏幕',exact:true}).click()
 const entry=page.locator('form').first()
 await expect(entry.getByRole('heading',{name:'快速记录 · 屏幕',exact:true})).toBeVisible()
 await entry.getByText('精确时间、地点与备注（可选）',{exact:true}).click()
 await entry.getByText('填写开始和结束时间，由系统计算时长',{exact:true}).click()
 async function dateTime(label:string,value:string){const input=entry.locator('.el-form-item').filter({hasText:label}).getByRole('combobox');await input.fill(value);await input.press('Enter');await input.press('Escape')}
 await dateTime('开始时间',date+' 18:00:00')
 await dateTime('结束时间',date+' 18:30:00')
 await entry.getByRole('button',{name:'保存记录',exact:true}).click()
 await expect.poll(async()=>(await call<Day>(request,base+'/activity/'+date,session.accessToken)).summary?.screenMinutes).toBe(30)
 await expect(page.locator('.activity-toolbar').first().getByRole('combobox')).toHaveValue(date)
 // Different-device overlap is permitted; UI must show the server's union, not summed durations.
 await call(request,base+'/screen-sessions',session.accessToken,{deviceType:'TABLET',usageType:'LEARNING',startedAt:date+'T18:20:00',endedAt:date+'T18:40:00',durationMinutes:999},'POST')
 await page.reload()
 await expect(page.locator('.el-loading-mask:visible')).toHaveCount(0)
 const datePicker=page.locator('.activity-toolbar').first().getByRole('combobox')
 await expect(datePicker).toHaveValue(today)
 const selectedDay=page.waitForResponse(r=>r.url().endsWith(base+'/activity/'+date)&&r.request().method()==='GET')
 await datePicker.fill(date);await datePicker.press('Enter')
 // Escape after Enter can abort Chromium's newly started request, not just close the picker.
 expect((await selectedDay).ok()).toBeTruthy()
 await expect(page.locator('.activity-metrics').first()).toContainText('40 分钟')
 await page.getByRole('button',{name:'+ 屏幕',exact:true}).click()
 const section=page.locator('section.soft-card').filter({has:page.getByRole('heading',{name:'主动与背景屏幕',exact:true})})
 await expect(section).toContainText('其中教育 20 分钟')
 const history=page.locator('section.soft-card').filter({has:page.getByRole('heading',{name:'记录历史',exact:true})})
 for(const remaining of [1,0]){
  await history.getByRole('button',{name:'删除',exact:true}).first().click()
  await page.getByRole('dialog',{name:'删除记录',exact:true}).getByRole('button',{name:'删除',exact:true}).click()
  await expect.poll(async()=>(await call<Day>(request,base+'/activity/'+date,session.accessToken)).screenSessions.length).toBe(remaining)
  await expect(history.locator('.el-table__body-wrapper tbody tr')).toHaveCount(remaining)
 }
 await expect(section).toContainText('主动总量 未记录')
 await entry.getByRole('button',{name:'明确报告当天零屏幕',exact:true}).click()
 await page.getByRole('dialog',{name:'明确报告零屏幕',exact:true}).getByRole('button',{name:'确认记录',exact:true}).click()
 await expect.poll(async()=>(await call<Day>(request,base+'/activity/'+date,session.accessToken)).summary?.screenMinutes).toBe(0)
 const zero=(await call<Day>(request,base+'/activity/'+date,session.accessToken)).screenSessions[0]!
 expect(zero).toMatchObject({durationMinutes:0,reportedZero:true,dataQuality:'REPORTED_ZERO'})
 await expect(section).toContainText('主动总量 0 分钟')
 await page.screenshot({path:info.outputPath('screen-zero.png'),fullPage:true})
})

test('Course needs actual participation confirmation; viewer and pickup member cannot mutate health',async({page,request,browser},info)=>{
 test.setTimeout(90000)
 const suffix=Date.now()+'-'+info.project.name
 const owner=await call<Session>(request,'/api/v1/auth/register',undefined,{username:'activity-course-'+suffix,password:'Acceptance-Only-2026!',nickname:'课程家长'},'POST')
 const child=await call<{id:string}>(request,'/api/v1/children',owner.accessToken,{name:'课程活动验收',gender:'MALE',birthday:'2019-01-01',timezone:'Asia/Shanghai'},'POST'),base='/api/v1/children/'+child.id
 const today=(await call<Day>(request,base+'/activity/today',owner.accessToken)).childLocalDate,weekday=new Date(today+'T12:00:00Z').getUTCDay()||7
 const course=await call<{id:string}>(request,base+'/courses',owner.accessToken,{courseName:'实际体育课',courseType:'SCHOOL',status:'ACTIVE'},'POST')
 await call(request,'/api/v1/courses/'+course.id+'/schedules',owner.accessToken,{dayOfWeek:weekday,startTime:'09:00:00',endTime:'09:40:00',validFrom:today,isLastClassOfDay:false,pickupRequired:false,status:'ACTIVE'},'POST')
 await login(page,owner,child.id);await page.goto('/app/children/'+child.id+'/courses')
 await page.getByRole('button',{name:'记录为实际活动',exact:true}).click()
 const dialog=page.getByRole('dialog',{name:'记录为实际活动',exact:true})
 await expect(dialog.getByRole('button',{name:'保存实际活动',exact:true})).toBeDisabled()
 expect((await call<Day>(request,base+'/activity/today',owner.accessToken)).summary??null).toBeNull()
 await dialog.getByText('我确认孩子实际参与了上述活动',{exact:true}).click()
 await dialog.getByRole('button',{name:'保存实际活动',exact:true}).click()
 await expect(dialog).not.toBeVisible()
 await expect.poll(async()=>(await call<Day>(request,base+'/activity/today',owner.accessToken)).summary?.exerciseMinutes).toBe(40)
 for(const role of ['VIEWER','PICKUP_ONLY']){
  const member=await call<Session>(request,'/api/v1/auth/register',undefined,{username:role.toLowerCase()+'-'+suffix,password:'Acceptance-Only-2026!',nickname:role},'POST')
  const invite=await call<{inviteUrl:string}>(request,base+'/members/invitations',owner.accessToken,{invitee:member.user.username,relationType:'RELATIVE',memberRole:role,expiresInHours:24},'POST')
  await call(request,'/api/v1/member-invitations/'+invite.inviteUrl.replace(/^.*\/invite\//,'')+'/accept',member.accessToken,{},'POST')
  const context=await browser.newContext({...info.project.use}),memberPage=await context.newPage()
  try{
   await login(memberPage,member,child.id)
   await memberPage.goto('http://localhost:15173/app/children/'+child.id+'/activity')
   if(role==='VIEWER'){
    await expect(memberPage.getByText('只读模式，可查看记录与趋势',{exact:true})).toBeVisible()
    await expect(memberPage.locator('.activity-metrics').first()).toContainText('40 分钟')
    await expect(memberPage.getByRole('button',{name:'保存记录',exact:true})).toHaveCount(0)
   }else{
    await expect(memberPage.getByText('活动数据加载失败，请重试',{exact:true})).toBeVisible()
    await expect(memberPage.locator('.activity-metrics')).toHaveCount(0)
    await expect(memberPage.getByRole('link',{name:'运动与屏幕',exact:true})).toHaveCount(0)
    const denied=await request.get(backend+base+'/screen-sessions',{headers:{Authorization:'Bearer '+member.accessToken}})
    expect(denied.status()).toBe(403)
   }
   await memberPage.goto('http://localhost:15173/app/children/'+child.id+'/courses')
   await expect(memberPage.getByRole('heading',{name:'一周课程表',exact:true})).toBeVisible()
   await expect(memberPage.getByRole('button',{name:'记录为实际活动',exact:true})).toHaveCount(0)
  }finally{await context.close()}
 }
})
