import {test,expect} from '@playwright/test'
test('administrator publishes versioned development JSON and CSV without replacing history',async({page,request},info)=>{
 const backend=process.env.API_TEST_URL||'http://localhost:8080'
 test.skip(!process.env.E2E_ADMIN_USERNAME||!process.env.E2E_ADMIN_PASSWORD,'Isolated administrator fixture required')
 const login=await request.post(backend+'/api/v1/auth/login',{data:{username:process.env.E2E_ADMIN_USERNAME,password:process.env.E2E_ADMIN_PASSWORD}});expect(login.ok(),await login.text()).toBeTruthy();const session=(await login.json()).data
 await page.addInitScript(session=>{localStorage.setItem('accessToken',session.accessToken);localStorage.setItem('refreshToken',session.refreshToken)},session)
 await page.goto('/admin/development');await expect(page.getByRole('heading',{name:'发展与行为管理',exact:true})).toBeVisible()
 const code='DEV_'+info.project.name+'_'+Date.now(),name='仅测试的合成标准 '+code
 await page.getByLabel('版本数据').fill(JSON.stringify({standardCode:code,standardName:name,organization:'Synthetic only',version:'v1',sourceName:'Not clinical guidance',sourceUrl:'https://example.invalid/synthetic',licenseNote:'Synthetic fixture',milestones:[{milestoneCode:'TEST',domainId:'85000',nameCn:'合成条目非真实里程碑',applicableAgeMinMonths:0,applicableAgeMaxMonths:216,sortOrder:0}]}))
 await page.getByRole('checkbox').check();await page.getByRole('button',{name:'发布新版本',exact:true}).click();await expect(page.locator('.version').filter({hasText:name})).toContainText('v1')
 await page.locator('select').selectOption('CSV')
 await page.getByLabel('版本数据').fill('standardCode,standardName,organization,version,sourceName,sourceUrl,licenseNote,effectiveDate,milestoneCode,domainId,nameCn,nameEn,description,applicableAgeMinMonths,applicableAgeMaxMonths,sortOrder\n'+`${code},${name},Synthetic only,v2,Not clinical guidance,https://example.invalid/synthetic,Test only,,TEST,85000,合成条目非真实里程碑,,,0,216,0`)
 await expect(page.getByRole('checkbox')).not.toBeChecked();await page.getByRole('checkbox').check();await page.getByRole('button',{name:'发布新版本',exact:true}).click();await expect(page.locator('.version').filter({hasText:name})).toHaveCount(2)
 await page.locator('.version').filter({hasText:name}).first().getByRole('button',{name:'查看条目'}).click();await expect(page.locator('.el-table')).toContainText('合成条目非真实里程碑')
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+2)).toBeTruthy()
})
test('development records keep sources separate and private assessment attachments work',async({page,request},info)=>{
 const backend=process.env.API_TEST_URL||'http://localhost:8080'
 const registered=await request.post(backend+'/api/v1/auth/register',{data:{username:'dev-'+info.project.name+'-'+Date.now(),password:'Acceptance-Only-2026!',nickname:'发展家长'}})
 expect(registered.ok(),await registered.text()).toBeTruthy();const session=(await registered.json()).data,headers={Authorization:'Bearer '+session.accessToken}
 const created=await request.post(backend+'/api/v1/children',{headers,data:{name:'发展测试儿童',gender:'FEMALE',birthday:'2019-01-01',timezone:'Asia/Shanghai'}})
 expect(created.ok(),await created.text()).toBeTruthy();const child=(await created.json()).data
 const today=new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Shanghai'}).format(new Date()),yesterday=new Date(today+'T12:00:00Z');yesterday.setUTCDate(yesterday.getUTCDate()-1);const date=yesterday.toISOString().slice(0,10)
 for(const sourceType of ['PARENT','TEACHER']){const response=await request.post(backend+`/api/v1/children/${child.id}/behavior-observations`,{headers,data:{observedAt:date+'T12:00:00',behaviorCategory:'COOPERATION',contextType:sourceType==='PARENT'?'HOME':'SCHOOL',intensityLevel:'NOT_RECORDED',focusLevel:'GOOD',positiveBehavior:true,description:sourceType==='PARENT'?'一起整理积木':'与同伴完成合作活动',sourceType}});expect(response.ok(),await response.text()).toBeTruthy()}
 await page.addInitScript(({session,id})=>{localStorage.setItem('accessToken',session.accessToken);localStorage.setItem('refreshToken',session.refreshToken);localStorage.setItem('currentChildId',id)},{session,id:child.id})
 const errors:string[]=[];page.on('pageerror',e=>errors.push(e.message));await page.goto(`/app/children/${child.id}/development`)
 await expect(page.getByRole('heading',{name:'发展与行为',exact:true})).toBeVisible();await expect(page.locator('.record')).toHaveCount(2)
 await page.getByLabel('来源',{exact:true}).selectOption('TEACHER');await expect(page.locator('.record')).toHaveCount(1);await expect(page.locator('.record')).toContainText('与同伴完成合作活动')
 await page.getByLabel('来源',{exact:true}).selectOption('');await expect(page.locator('.record')).toHaveCount(2)
 await page.screenshot({path:info.outputPath('development-overview.png'),animations:'disabled'})
 await page.getByRole('tab',{name:'兴趣与优势',exact:true}).click();await page.getByRole('button',{name:'新增兴趣与优势'}).click()
 const dialog=page.getByRole('dialog'),field=(name:string)=>dialog.locator('.el-form-item').filter({has:page.locator('label',{hasText:name})})
 await field('记录类型').locator('.el-select__wrapper').click();await page.getByRole('option',{name:'兴趣',exact:true}).click()
 await field('领域').locator('.el-select__wrapper').click();await page.getByRole('option',{name:'阅读',exact:true}).click()
 await field('名称').locator('textarea').fill('喜欢绘本故事');await dialog.getByRole('button',{name:'保存',exact:true}).click();await expect(dialog).not.toBeVisible();await expect(page.locator('.record')).toContainText('喜欢绘本故事')
 const assessment=await request.post(backend+`/api/v1/children/${child.id}/development-assessments`,{headers,data:{assessmentDate:date,assessmentType:'LEARNING',assessmentName:'合成验收报告（非量表）',sourceName:'仅验收使用',sourceType:'PROFESSIONAL_ASSESSMENT',percentile:12.3456,publishToTimeline:false}})
 expect(assessment.ok(),await assessment.text()).toBeTruthy();const report=(await assessment.json()).data
 await page.getByRole('tab',{name:'专业评估',exact:true}).click();await page.locator('.record').getByRole('button',{name:'查看 / 编辑'}).click();await expect(dialog).toContainText('原报告领域结果')
 await dialog.locator('input[type=file]').setInputFiles({name:'development-private.pdf',mimeType:'application/pdf',buffer:Buffer.from('%PDF-1.4\nSynthetic assessment fixture')});await expect(dialog.getByRole('button',{name:'development-private.pdf',exact:true})).toBeVisible()
 const attached=await request.get(backend+`/api/v1/children/${child.id}/health-attachments`,{headers,params:{ownerType:'DEVELOPMENT_ASSESSMENT',ownerId:report.id}});const file=(await attached.json()).data[0]
 expect((await request.get(backend+`/api/v1/health-attachments/${file.id}/download`)).status()).toBe(401)
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+2)).toBeTruthy();await page.screenshot({path:info.outputPath('development-private-assessment.png'),animations:'disabled'});expect(errors).toEqual([])
})
