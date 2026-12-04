import {test,expect} from '@playwright/test'
import {execFileSync} from 'node:child_process'

test('notification inbox, personal preferences and private delivery on desktop/mobile',async({page,request},info)=>{
 const backend=process.env.API_TEST_URL||'http://localhost:8080'
 const username='notice-'+info.project.name+'-'+Date.now()
 const register=await request.post(backend+'/api/v1/auth/register',{data:{username,password:'Acceptance-Only-2026!',nickname:'通知验收'}})
 expect(register.ok(),await register.text()).toBeTruthy();const session=(await register.json()).data
 const headers={Authorization:'Bearer '+session.accessToken}
 const me=await request.get(backend+'/api/v1/auth/me',{headers});expect(me.ok(),await me.text()).toBeTruthy()
 const user=(await me.json()).data
 await page.addInitScript(session=>{localStorage.setItem('accessToken',session.accessToken);localStorage.setItem('refreshToken',session.refreshToken)},session)
 const errors:string[]=[];page.on('pageerror',e=>errors.push(e.message))
 await page.goto('/app/settings/notifications');await expect(page.getByRole('heading',{name:'通知设置',exact:true})).toBeVisible()
 await expect(page.getByText('服务器尚未启用浏览器推送；站内通知仍可使用')).toBeVisible()
 await expect(page.getByRole('button',{name:'开启浏览器通知',exact:true})).toBeDisabled()
 await page.getByRole('button',{name:'保存通知设置',exact:true}).click();await expect(page.getByText('通知设置已保存', {exact:true})).toBeVisible()
 await page.getByRole('button',{name:'保存分类偏好',exact:true}).click();await expect(page.getByText('分类偏好已保存',{exact:true})).toBeVisible()
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+2)).toBeTruthy()
 await page.screenshot({path:info.outputPath('notification-settings.png'),animations:'disabled'})
 await page.goto('/app/notifications');await expect(page.getByRole('heading',{name:'通知中心',exact:true})).toBeVisible();await expect(page.locator('.el-empty').getByText('暂时没有通知',{exact:true})).toBeVisible()
 // Synthetic fixture in an explicitly isolated database, not a public arbitrary-send API.
 if(process.env.NOTIFICATION_E2E_MYSQL&&/^(notification|reports)_[a-z0-9_]+$/.test(process.env.NOTIFICATION_E2E_DB||'')){
  const uid=String(user.id??user.userId);expect(uid).toMatch(/^\d+$/)
  const event=BigInt(Date.now())*1000n+(info.project.name==='mobile'?10n:20n),recipient=event+1n,delivery=event+2n
  execFileSync(process.env.NOTIFICATION_E2E_MYSQL,['--socket='+process.env.NOTIFICATION_E2E_SOCKET,'-uroot',process.env.NOTIFICATION_E2E_DB!,'-e',`INSERT INTO notification_event(id,event_type,category,level,source_type,template_code,template_version,locale,title,content,privacy_level,action_type,action_target,scheduled_at,expires_at,dedup_key) VALUES(${event},'E2E','SYSTEM','INFO','E2E','PUSH_TEST',1,'zh-CN','浏览器验收通知','仅合成测试内容','NORMAL','OPEN_INBOX','/app/notifications',UTC_TIMESTAMP(),UTC_TIMESTAMP()+INTERVAL 1 DAY,'e2e:${event}'); INSERT INTO notification_recipient(id,notification_event_id,user_id,recipient_status) VALUES(${recipient},${event},${uid},'DELIVERED'); INSERT INTO notification_delivery(id,notification_recipient_id,channel,provider_code,delivery_status,next_attempt_at) VALUES(${delivery},${recipient},'IN_APP','IN_APP','DELIVERED',UTC_TIMESTAMP());`])
  await page.getByRole('button',{name:'刷新',exact:true}).click();await expect(page.locator('.notice')).toContainText('浏览器验收通知')
  await page.getByRole('button',{name:'全部标为已读',exact:true}).click();await expect(page.locator('.notice.unread')).toHaveCount(0)
  const detail=await request.get(backend+`/api/v1/notifications/${recipient}`,{headers});expect(detail.ok(),await detail.text()).toBeTruthy();expect((await detail.json()).data.acknowledgedAt??null).toBeNull()
  const outsider=await request.post(backend+'/api/v1/auth/register',{data:{username:username+'-other',password:'Acceptance-Only-2026!',nickname:'其他账号'}});const other=(await outsider.json()).data
  expect((await request.get(backend+`/api/v1/notifications/${recipient}`,{headers:{Authorization:'Bearer '+other.accessToken}})).status()).toBe(404)
 }
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+2)).toBeTruthy();await page.screenshot({path:info.outputPath('notification-center.png'),animations:'disabled'});expect(errors).toEqual([])
})

test('notification admin route switching and template catalog',async({page,request},info)=>{
 test.skip(!process.env.E2E_ADMIN_USERNAME||!process.env.E2E_ADMIN_PASSWORD,'Administrator fixture required')
 const login=await request.post((process.env.API_TEST_URL||'http://localhost:8080')+'/api/v1/auth/login',{data:{username:process.env.E2E_ADMIN_USERNAME,password:process.env.E2E_ADMIN_PASSWORD}})
 expect(login.ok(),await login.text()).toBeTruthy();const session=(await login.json()).data
 await page.addInitScript(session=>{localStorage.setItem('accessToken',session.accessToken);localStorage.setItem('refreshToken',session.refreshToken)},session)
 await page.goto('/admin/notifications');await expect(page.getByRole('heading',{name:'通知投递管理',exact:true})).toBeVisible()
 await page.locator('.heading').getByRole('link',{name:'模板管理',exact:true}).click();await expect(page.getByRole('heading',{name:'通知模板',exact:true})).toBeVisible();await expect(page.locator('article').filter({hasText:'PUSH_TEST'}).first()).toBeVisible()
 await page.locator('.heading').getByRole('link',{name:'投递管理',exact:true}).click();await expect(page.getByRole('heading',{name:'通知投递管理',exact:true})).toBeVisible()
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+2)).toBeTruthy();await page.screenshot({path:info.outputPath('notification-admin.png'),animations:'disabled'})
})
