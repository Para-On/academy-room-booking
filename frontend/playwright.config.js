import {defineConfig} from '@playwright/test'
const mvnw = process.platform === 'win32' ? 'mvnw.cmd' : './mvnw'
export default defineConfig({
  testDir:'./e2e',
  use:{channel:process.env.PW_CHANNEL,baseURL:'http://127.0.0.1:5213',trace:'retain-on-failure'},
  // Starts the API and Vite when they are not already running. The database must be up.
  webServer:[
    {command:`${mvnw} -q spring-boot:run`,cwd:'../backend',url:'http://127.0.0.1:8113/actuator/health',
      reuseExistingServer:true,timeout:180000},
    {command:'npm run dev',url:'http://127.0.0.1:5213',reuseExistingServer:!process.env.CI}
  ]
})
