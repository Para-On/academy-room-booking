import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    host: '127.0.0.1', port: 5213, strictPort: true,
    proxy: { '/api': 'http://127.0.0.1:8113' }
  },
  test: { environment: 'jsdom', include: ['src/**/*.test.{js,jsx}'] }
})
