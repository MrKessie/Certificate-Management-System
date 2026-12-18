import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Spring Boot serves the built app from classpath:/static/app, which is reachable at /static/app/.
// In development (npm run dev) Vite serves the app on :5173 and forwards API calls to Spring on :8080.
const BACKEND = process.env.CMS_BACKEND_URL || 'http://localhost:8080';
const apiPrefixes = [
  '/certificate-management-system',
  '/certificate',
  '/info',
  '/register',
  '/user-activity',
  '/perform_login',
  '/logout',
];

export default defineConfig(({ command }) => ({
  plugins: [react()],
  base: command === 'build' ? '/static/app/' : '/',
  build: {
    outDir: '../src/main/resources/static/app',
    emptyOutDir: true,
    chunkSizeWarningLimit: 1500,
  },
  server: {
    port: 5173,
    proxy: Object.fromEntries(apiPrefixes.map((p) => [p, { target: BACKEND, changeOrigin: true }])),
  },
}));
