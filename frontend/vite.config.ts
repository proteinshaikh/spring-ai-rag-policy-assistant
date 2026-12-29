import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  // Two pages: the chat, and the guide that explains the AI.
  build: { rolldownOptions: { input: ['index.html', 'learn.html'] } },
  server: {
    // These calls go to Spring Boot, so the browser needs no CORS setup.
    proxy: {
      '/ask': 'http://localhost:8080',
      '/requests': 'http://localhost:8080',
      '/statements': 'http://localhost:8080',
    },
  },
})
