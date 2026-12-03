import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// In development the React app runs on :5173 and calls the Spring Boot API on :8080 through this proxy,
// so no CORS setup is needed locally. In staging/production set VITE_API_BASE (see .env.example).
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://127.0.0.1:8080',
      '/media': 'http://127.0.0.1:8080'
    }
  }
});
