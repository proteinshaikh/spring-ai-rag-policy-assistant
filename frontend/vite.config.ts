import react from '@vitejs/plugin-react'
import {defineConfig} from 'vite'

export default defineConfig({
    plugins: [react()],
    server: {
        // These calls go to Spring Boot, so the browser needs no CORS setup.
        proxy: {
            '/ask': 'http://localhost:8080',
            '/requests': 'http://localhost:8080',
            '/statements': 'http://localhost:8080',
        },
    },
})
