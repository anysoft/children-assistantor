import {test,expect} from '@playwright/test'

test('caregiver can record a one-eye school screening and delete it',async({page,request})=>{
 const backend=process.env.API_TEST_URL||'http://localhost:8080'
 const registration=await request.post(backend+'/api/v1/auth/register',{data:{username:'preventive-'+Date.now(),password:'Acceptance-Only-2026!',nickname:'保健家长'}})
 expect(registration.ok(),await registration.text()).toBeTruthy()
 const session=(await registration.json()).data
 const created=await request.post(backend+'/api/v1/children',{headers:{Authorization:'Bearer '+session.accessToken},data:{name:'保健测试儿童',gender:'MALE',birthday:'2020-01-01',timezone:'Asia/Shanghai'}})
 expect(created.ok(),await created.text()).toBeTruthy()
 const child=(await created.json()).data
 await page.addInitScript(({session,id})=>{localStorage.setItem('accessToken',session.accessToken);localStorage.setItem('refreshToken',session.refreshToken);localStorage.setItem('currentChildId',id)},{session,id:child.id})
 const errors:string[]=[];page.on('pageerror',error=>errors.push(error.message))
 await page.goto('/app/children/'+child.id+'/preventive-care')
 await expect(page.getByRole('heading',{name:'儿童保健',exact:true,level:1})).toBeVisible()
 await page.getByRole('tab',{name:'视力检查',exact:true}).click()
 await page.getByRole('button',{name:'记录视力检查'}).click()
 const dialog=page.getByRole('dialog')
 const field=(label:string)=>dialog.locator('.el-form-item').filter({has:page.locator('label',{hasText:label})})
 await field('检查日期').locator('input').fill('2026-09-01')
 await field('检查日期').locator('input').press('Tab')
 await field('检查类型').locator('.el-select__wrapper').click()
 await page.getByRole('option',{name:'学校筛查',exact:true}).click()
 await field('视力标度').locator('.el-select__wrapper').click()
 await page.getByRole('option',{name:'小数视力',exact:true}).click()
 await field('右眼裸眼视力').locator('input').fill('0.8')
 await dialog.getByRole('button',{name:'保存',exact:true}).click()
 await expect(dialog).not.toBeVisible()
 await expect(page.locator('.history')).toContainText('右 0.8 / 左 未记录')
 await page.locator('.history').getByRole('button',{name:'删除',exact:true}).click()
 await page.getByRole('dialog',{name:'确认删除'}).getByRole('button',{name:'删除',exact:true}).click()
 await expect(page.locator('.history')).toHaveCount(0)
 expect(errors).toEqual([])
})

test('physical exam links professional measurements and private reports',async({page,request},info)=>{
 const backend=process.env.API_TEST_URL||'http://localhost:8080'
 const registered=await request.post(backend+'/api/v1/auth/register',{data:{username:'physical-ui-'+Date.now(),password:'Acceptance-Only-2026!',nickname:'体检家长'}})
 expect(registered.ok(),await registered.text()).toBeTruthy();const session=(await registered.json()).data
 const headers={Authorization:'Bearer '+session.accessToken}
 const created=await request.post(backend+'/api/v1/children',{headers,data:{name:'体检测试儿童',gender:'MALE',birthday:'2020-01-01',timezone:'Asia/Shanghai'}})
 expect(created.ok(),await created.text()).toBeTruthy();const child=(await created.json()).data
 const examResponse=await request.post(backend+`/api/v1/children/${child.id}/physical-exams`,{headers,data:{examDate:'2026-09-01',examType:'SCHOOL_PHYSICAL',recordSource:'SCHOOL',growth:{measurementDate:'2026-09-01',heightCm:120,weightKg:22,measurementSource:'PHYSICAL_EXAM'},vision:{examDate:'2026-09-01',examType:'PHYSICAL_EXAM',acuityScale:'DECIMAL',uncorrectedVisualAcuityRight:0.8,recordSource:'SCHOOL',refractions:[]}}})
 expect(examResponse.ok(),await examResponse.text()).toBeTruthy();const detail=(await examResponse.json()).data
 expect(detail.exam.growthRecordId).toBeTruthy();expect(detail.exam.visionExamId).toBeTruthy()
 await page.addInitScript(({session,id})=>{localStorage.setItem('accessToken',session.accessToken);localStorage.setItem('refreshToken',session.refreshToken);localStorage.setItem('currentChildId',id)},{session,id:child.id})
 await page.goto('/app/children/'+child.id+'/preventive-care')
 await page.getByRole('tab',{name:'体检',exact:true}).click()
 await page.locator('.history').getByRole('button',{name:'编辑',exact:true}).click()
 await expect(page.getByRole('dialog')).toContainText('身高 120 cm')
 await page.locator('input[type=file]').setInputFiles({name:'test-report.pdf',mimeType:'application/pdf',buffer:Buffer.from('%PDF-1.4\nsynthetic fixture')})
 await expect(page.getByRole('button',{name:'test-report.pdf',exact:true})).toBeVisible()
 const attachmentList=await request.get(backend+`/api/v1/children/${child.id}/health-attachments`,{headers,params:{ownerType:'PHYSICAL_EXAM',ownerId:detail.exam.id}})
 const attachment=(await attachmentList.json()).data[0]
 const anonymous=await request.get(backend+`/api/v1/health-attachments/${attachment.id}/download`)
 expect(anonymous.status()).toBe(401)
 const download=await request.get(backend+`/api/v1/health-attachments/${attachment.id}/download`,{headers})
 expect(download.ok()).toBeTruthy();expect(download.headers()['content-disposition']).toContain('attachment')
 expect(download.headers()['cache-control']).toContain('no-store')
 await page.getByRole('button',{name:'test-report.pdf',exact:true}).scrollIntoViewIfNeeded()
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+2)).toBeTruthy()
 await page.screenshot({path:info.outputPath('physical-private-report.png'),animations:'disabled'})
})

test('administrator publishes an explicitly verified synthetic schedule version',async({page,request})=>{
 const backend=process.env.API_TEST_URL||'http://localhost:8080'
 test.skip(!process.env.E2E_ADMIN_USERNAME||!process.env.E2E_ADMIN_PASSWORD,'Isolated administrator fixture required')
 const logged=await request.post(backend+'/api/v1/auth/login',{data:{username:process.env.E2E_ADMIN_USERNAME,password:process.env.E2E_ADMIN_PASSWORD}})
 expect(logged.ok(),await logged.text()).toBeTruthy();const session=(await logged.json()).data
 const headers={Authorization:'Bearer '+session.accessToken},code='SYNTHETIC_UI_'+Date.now()
 const standardName='非临床合成验收计划 '+code
 const created=await request.post(backend+'/api/v1/admin/vaccine-definitions',{headers,data:{vaccineCode:code,nameCn:'仅供验收的合成疫苗',vaccineType:'OTHER'}})
 expect(created.ok(),await created.text()).toBeTruthy();const vaccine=(await created.json()).data
 await page.addInitScript(session=>{localStorage.setItem('accessToken',session.accessToken);localStorage.setItem('refreshToken',session.refreshToken)},session)
 await page.goto('/admin/preventive-care')
 await expect(page.getByRole('heading',{name:'儿童保健管理'})).toBeVisible()
 await page.locator('.el-select__wrapper').first().click();await page.getByRole('option',{name:'地区 / 版本接种计划'}).click()
 await page.getByRole('textbox',{name:'接种计划 JSON'}).fill(JSON.stringify({standardCode:code,standardName,countryCode:'TEST',regionCode:'TEST',version:'v1',sourceName:'Synthetic fixture — not medical guidance',sourceUrl:'https://example.invalid/test',effectiveFrom:'2020-01-01',entries:[{vaccineId:vaccine.id,doseNumber:1,recommendedAgeMinDays:0,recommendedAgeMaxDays:3000,isRequired:false,sortOrder:0}]}))
 await page.getByText('我已核实来源、地区、版本与全部剂次，不使用未经验证的生成数据。',{exact:true}).click()
 await expect(page.getByRole('checkbox')).toBeChecked()
 await page.getByRole('button',{name:'导入并发布',exact:true}).click()
 await expect(page.locator('.el-table').first()).toContainText(standardName)
 const csvName='CSV 合成验收版本 '+code
 const csv='standardCode,standardName,countryCode,regionCode,version,sourceName,sourceUrl,effectiveFrom,effectiveTo,vaccineId,doseNumber,recommendedAgeMinDays,recommendedAgeMaxDays,recommendedIntervalDays,isRequired,notes,sortOrder\n'+`${code},${csvName},TEST,TEST,v2,Synthetic fixture only,https://example.invalid/test,2020-01-01,,${vaccine.id},1,0,3000,,false,,0`
 await page.getByLabel('接种计划 CSV',{exact:true}).setInputFiles({name:'synthetic.csv',mimeType:'text/csv',buffer:Buffer.from(csv)})
 await expect(page.getByRole('textbox',{name:'接种计划 JSON'})).toHaveValue(/CSV 合成验收版本/)
 await expect(page.getByRole('checkbox')).not.toBeChecked()
 await page.getByRole('checkbox').check()
 await page.getByRole('button',{name:'导入并发布',exact:true}).click()
 await expect(page.locator('.el-table').first()).toContainText(csvName)
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+2)).toBeTruthy()
})
