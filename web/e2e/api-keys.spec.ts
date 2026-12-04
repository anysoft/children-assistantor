import {expect, test} from '@playwright/test'

test('API Key creation, one-time display and revocation with isolated mock data', async ({page}, testInfo) => {
  const secret = 'ca_browser-only.test-secret-never-persisted'
  const scopes = [
    {code: 'CHILD_READ', label: '读取儿童档案', description: '读取指定儿童的基本档案'},
    {code: 'DAILY_READ', label: '读取每日记录', description: '读取每日关爱记录'},
    {code: 'DAILY_WRITE', label: '修改每日记录', description: '写入每日关爱记录'},
    {code: 'GROWTH_READ', label: '读取成长记录', description: '读取成长测量记录'},
    {code: 'GROWTH_WRITE', label: '修改成长记录', description: '写入成长测量记录'},
    {code: 'TASK_READ', label: '读取任务', description: '读取每日任务'},
    {code: 'TASK_WRITE', label: '更新任务', description: '更新每日任务状态'},
    {code: 'ALERT_READ', label: '读取告警', description: '读取儿童告警'},
    {code: 'ALERT_WRITE', label: '确认告警', description: '确认儿童告警'},
    {code: 'COURSE_READ', label: '读取课表', description: '读取儿童课程安排'},
  ]
  let rows: Record<string, unknown>[] = []
  let denied = false
  let submitted: Record<string, any> | null = null
  await page.addInitScript(() => {
    localStorage.setItem('ui-language', 'zh')
    localStorage.setItem('accessToken', 'mock-session-token')
    localStorage.setItem('user', JSON.stringify({id: '1', username: 'browser-test', nickname: '测试家长', platformRoles: []}))
  })
  await page.route('**/api/v1/**', async route => {
    const request = route.request()
    const path = new URL(request.url()).pathname
    let data: unknown = {}
    if (path === '/api/v1/me/children') data = [{childId: '101', name: '小芽', memberRole: 'CHILD_OWNER', relationType: 'FATHER'}]
    else if (path === '/api/v1/me/api-keys/scopes') data = scopes
    else if (path === '/api/v1/me/api-keys' && request.method() === 'POST') {
      submitted = request.postDataJSON()
      if (denied) {
        await route.fulfill({status: 403, json: {code: 40301, message: '无权为该儿童授权所选操作', data: null}})
        return
      }
      const key = {id: '201', name: submitted!.name, prefix: 'ca_browser', scopes: submitted!.scopes, childIds: submitted!.childIds, expiresAt: '2027-03-05T00:00:00Z', createdAt: '2026-12-05T00:00:00Z', lastUsedAt: null, lastUsedIp: null, revokedAt: null, status: 'ACTIVE'}
      rows = [key]
      data = {apiKey: key, secret}
    } else if (path === '/api/v1/me/api-keys') data = rows
    else if (path === '/api/v1/me/api-keys/201' && request.method() === 'DELETE') {
      rows = rows.map(row => ({...row, status: 'REVOKED', revokedAt: '2026-12-05T01:00:00Z'}))
      data = null
    } else if (path.includes('unread')) data = {totalUnread: 0}
    await route.fulfill({json: {code: 0, message: 'success', data}})
  })

  await page.goto('/app/account')
  await page.getByRole('tab', {name:'API 授权'}).click()
  await expect(page.getByRole('heading', {name: 'API Key · Agent 接入'})).toBeVisible()
  await page.getByRole('button', {name: '创建 API Key', exact: true}).click()
  const form = page.getByRole('dialog', {name: '创建 API Key', exact: true})
  await form.getByPlaceholder('例如：家庭关爱 Agent').fill('家庭关爱助手')
  await form.getByRole('button', {name: '创建密钥', exact: true}).click()
  await expect(form.getByText('请至少选择一位儿童', {exact: true})).toBeVisible()
  await form.locator('.el-select').click()
  await page.getByRole('option', {name: '小芽', exact: true}).click()
  await form.getByPlaceholder('例如：家庭关爱 Agent').click()
  await expect(form.getByRole('checkbox', {name: /修改每日记录/})).not.toBeChecked()
  await form.locator('.el-checkbox').filter({hasText: '修改每日记录'}).click()
  await expect(form.getByRole('checkbox', {name: /修改每日记录/})).toBeChecked()
  await expect(form.getByText(/已选择修改权限/)).toBeVisible()

  denied = true
  await form.getByRole('button', {name: '创建密钥', exact: true}).click()
  await expect(form.getByText('无权为该儿童授权所选操作', {exact: true})).toBeVisible()
  await expect(form).toBeVisible()
  denied = false
  await form.getByRole('button', {name: '创建密钥', exact: true}).click()
  const oneTime = page.getByRole('dialog', {name: 'API Key 已创建', exact: true})
  await expect(oneTime.getByRole('textbox', {name: '完整 API Key'})).toHaveValue(secret)
  expect(submitted!.childIds).toEqual(['101'])
  expect(submitted!.scopes).toContain('DAILY_WRITE')
  expect(submitted!.scopes).not.toContain('TASK_WRITE')
  expect(submitted!.expiresInDays).toEqual(90)
  const stored = await page.evaluate(() => JSON.stringify({local: {...localStorage}, session: {...sessionStorage}}))
  expect(stored).not.toContain(secret)
  await oneTime.getByRole('button', {name: '我已保存，关闭'}).click()
  await expect(oneTime).not.toBeVisible()
  await expect(page.getByRole('textbox', {name: '完整 API Key'})).toHaveCount(0)
  await expect(page.locator('body')).not.toContainText(secret)
  await page.reload()
  await page.getByRole('tab', {name:'API 授权'}).click()
  await expect(page.getByText('家庭关爱助手', {exact: true})).toBeVisible()
  await expect(page.locator('.api-key-manager .el-loading-mask')).toBeHidden()
  await expect(page.getByRole('textbox', {name: '完整 API Key'})).toHaveCount(0)
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1)).toBe(true)
  await page.locator('.key-row').scrollIntoViewIfNeeded()
  await expect(page.getByText('使用中', {exact: true})).toBeVisible()
  await page.screenshot({path: `/tmp/api-key-${testInfo.project.name}.png`, fullPage: true, scale: 'css'})
  await page.getByRole('button', {name: '撤销', exact: true}).click()
  await page.getByRole('button', {name: '撤销密钥', exact: true}).click()
  await expect(page.getByText('已撤销', {exact: true})).toBeVisible()
  await expect(page.getByRole('button', {name: '撤销', exact: true})).toHaveCount(0)
})

test('账号范围下按分类勾选、全选与缩小已有密钥权限', async ({page}) => {
  const options = [
    {code: 'GET:/children/{childId}/temperatures', category: '体温', label: '查询体温', effect: 'READ', accountOnly: false},
    {code: 'POST:/children/{childId}/temperatures', category: '体温', label: '新增体温', effect: 'WRITE', accountOnly: false},
    {code: 'GET:/notifications', category: '通知', label: '查看通知', effect: 'READ', accountOnly: true},
  ].map(o => ({...o, description: o.code}))
  const key = {id: '1', name: '关爱记录助手', prefix: 'ca_demo', status: 'ACTIVE', childIds: ['10'], accountWide: false,
    scopes: [options[0].code], createdAt: '2026-12-01T00:00:00Z', expiresAt: '2027-01-01T00:00:00Z'}
  let updated: any
  await page.addInitScript(() => {
    localStorage.setItem('ui-language', 'zh')
    localStorage.setItem('accessToken', 'test-token')
    localStorage.setItem('user', JSON.stringify({id:'1',username:'parent',platformRoles:[]}))
  })
  await page.route('**/api/v1/**', async route => {
    const path = new URL(route.request().url()).pathname
    let data: unknown = {}
    if (path.endsWith('/me/api-keys/scopes')) data = options
    else if (path.endsWith('/me/api-keys')) data = [key]
    else if (path.endsWith('/me/api-keys/1/permissions')) { updated = route.request().postDataJSON(); Object.assign(key, updated) }
    else if (path.endsWith('/me/children')) data = [{childId:'10',name:'小禾',memberRole:'CHILD_OWNER'}]
    await route.fulfill({json: {code:0,message:'success',data}})
  })
  await page.goto('/app/account')
  await page.getByRole('tab', {name:'API 授权'}).click()
  await page.getByRole('button', {name:'配置权限'}).click()
  const dialog = page.getByRole('dialog', {name:'配置 API Key 权限'})
  await dialog.getByText('整个账号', {exact:true}).click()
  await dialog.getByText('全选可授权操作', {exact:true}).click()
  await expect(dialog.getByText('3 项已选')).toBeVisible()
  await dialog.getByRole('button',{name:'保存授权'}).click()
  await expect(dialog).not.toBeVisible()
  expect(updated.accountWide).toBe(true)
  expect(updated.scopes.sort()).toEqual(options.map(s => s.code).sort())
  expect(updated.childIds).toEqual([])
  await page.getByRole('button', {name:'配置权限'}).click()
  await dialog.getByPlaceholder('搜索分类、操作或接口路径').fill('体温')
  await dialog.getByText('全选本组匹配项', {exact:true}).click()
  await dialog.getByRole('button',{name:'保存授权'}).click()
  await expect(dialog).not.toBeVisible()
  expect(updated.scopes).toEqual(['GET:/notifications'])
})
