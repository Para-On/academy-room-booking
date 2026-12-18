import {defineConfig} from '@playwright/test'
export default defineConfig({
  testDir:'./e2e',
  use:{channel:process.env.PW_CHANNEL,baseURL:'http://127.0.0.1:5213',trace:'retain-on-failure'},
  webServer:{command:'npm run dev',url:'http://127.0.0.1:5213',reuseExistingServer:!process.env.CI}
})
