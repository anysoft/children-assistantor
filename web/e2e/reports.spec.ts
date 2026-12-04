import {test,expect} from '@playwright/test'
test('family report generation, immutable revision, private exports and record view',async({page,request},info)=>{
 const backend=process.env.API_TEST_URL||'http://localhost:8080'
 const registered=await request.post(backend+'/api/v1/auth/register',{data:{username:'report-'+info.project.name+'-'+Date.now(),password:'Acceptance-Only-2026!',nickname:'报告家长'}})
 expect(registered.ok(),await registered.text()).toBeTruthy();const session=(await registered.json()).data,headers={Authorization:'Bearer '+session.accessToken}
 const created=await request.post(backend+'/api/v1/children',{headers,data:{name:'报告测试儿童',gender:'FEMALE',birthday:'2019-01-01',timezone:'Asia/Shanghai'}})
 expect(created.ok(),await created.text()).toBeTruthy();const child=(await created.json()).data
 await page.addInitScript(({session,id})=>{localStorage.setItem('accessToken',session.accessToken);localStorage.setItem('refreshToken',session.refreshToken);localStorage.setItem('currentChildId',id)},{session,id:child.id})
 const errors:string[]=[];page.on('pageerror',e=>errors.push(e.message))
 await page.goto(`/app/children/${child.id}/reports`);await expect(page.getByRole('heading',{name:'报告与档案',exact:true})).toBeVisible()
 await page.getByRole('button',{name:'生成报告',exact:true}).click();await expect(page.locator('.cover')).toContainText('已生成',{timeout:25000});await expect(page.locator('.report-section')).not.toHaveCount(0)
 const id=page.url().split('/').at(-1)!,before=await request.get(backend+`/api/v1/reports/${id}`,{headers});expect(before.ok(),await before.text()).toBeTruthy();const original=(await before.json()).data
 const downloadPromise=page.waitForEvent('download');await page.getByRole('button',{name:'下载 PDF',exact:true}).click();const download=await downloadPromise;expect(download.suggestedFilename()).toMatch(/\.pdf$/);await download.saveAs(info.outputPath('family-report.pdf'))
 expect((await request.get(backend+`/api/v1/reports/${id}/pdf`)).status()).toBe(401)
 await page.getByRole('button',{name:'重新生成新修订',exact:true}).click();await expect(page.locator('.cover')).toContainText('修订 2');await expect(page.locator('.cover')).toContainText('已生成',{timeout:25000})
 const old=await request.get(backend+`/api/v1/reports/${id}`,{headers});expect((await old.json()).data.snapshot.snapshotHash).toBe(original.snapshot.snapshotHash)
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+2)).toBeTruthy();await page.screenshot({path:info.outputPath('report-detail.png'),animations:'disabled'})
 await page.goto(`/app/children/${child.id}/report-settings`);await expect(page.getByRole('heading',{name:'报告设置',exact:true})).toBeVisible();await page.getByRole('button',{name:'保存报告设置',exact:true}).click();await expect(page.getByText('报告设置已保存',{exact:true})).toBeVisible()
 await page.goto(`/app/children/${child.id}/record`);await expect(page.getByRole('heading',{name:'长期成长档案',exact:true})).toBeVisible();await expect(page.getByText('这段时间没有已发布的重要事件',{exact:true})).toBeVisible();expect(errors).toEqual([])
})
test('report administration starts with job metadata and template versions',async({page,request},info)=>{
 test.skip(!process.env.E2E_ADMIN_USERNAME||!process.env.E2E_ADMIN_PASSWORD,'Administrator fixture required')
 const login=await request.post((process.env.API_TEST_URL||'http://localhost:8080')+'/api/v1/auth/login',{data:{username:process.env.E2E_ADMIN_USERNAME,password:process.env.E2E_ADMIN_PASSWORD}});expect(login.ok(),await login.text()).toBeTruthy();const session=(await login.json()).data
 await page.addInitScript(session=>{localStorage.setItem('accessToken',session.accessToken);localStorage.setItem('refreshToken',session.refreshToken)},session)
 await page.goto('/admin/reports');await expect(page.getByRole('heading',{name:'报告管理',exact:true})).toBeVisible();await expect(page.locator('.templates article')).not.toHaveCount(0)
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+2)).toBeTruthy();await page.screenshot({path:info.outputPath('report-admin.png'),animations:'disabled'})
})
