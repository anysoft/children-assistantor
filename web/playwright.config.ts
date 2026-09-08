import {defineConfig,devices} from '@playwright/test'
export default defineConfig({
 testDir:'./e2e',timeout:45000,fullyParallel:false,
 use:{baseURL:process.env.WEB_TEST_URL||'http://localhost:15173',trace:'retain-on-failure'},
 projects:[{name:'desktop',use:{...devices['Desktop Chrome']}},{name:'mobile',use:{...devices['Pixel 5']}}],
 reporter:'list'
})
