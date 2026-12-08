import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// The browser calls /api/... and Vite forwards it to Spring Boot,
// so no CORS setup is needed in the backend.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': { target: 'http://127.0.0.1:8080', changeOrigin: true },
      '/ai': {
        target: 'http://127.0.0.1:8000',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/ai/, ''),
      },
    },
  },
})