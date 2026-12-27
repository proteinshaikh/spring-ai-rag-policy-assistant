import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  server: {
    // Calls to /ask go to Spring Boot, so the browser needs no CORS setup.
    proxy: { '/ask': 'http://localhost:8080' },
  },
})
