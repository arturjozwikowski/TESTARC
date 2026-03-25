import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 3000,
    proxy: {
      '/api/v1/import': { target: 'http://localhost:8001', changeOrigin: true, rewrite: (p) => p.replace('/api/v1/import', '/api/v1') },
      '/api/v1/matching': { target: 'http://localhost:8002', changeOrigin: true, rewrite: (p) => p.replace('/api/v1/matching', '/api/v1') },
      '/api/v1/handoff': { target: 'http://localhost:8003', changeOrigin: true, rewrite: (p) => p.replace('/api/v1/handoff', '/api/v1') },
    },
  },
})
