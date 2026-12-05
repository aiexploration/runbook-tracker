/// <reference types="vitest" />
import {defineConfig} from 'vite';
import react from '@vitejs/plugin-react';

// The dev server proxies /api to the backend so the browser sees one origin, as with nginx.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {'/api': {target: 'http://localhost:8080', changeOrigin: true}},
  },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: ['./src/test/setup.ts'],
    css: false,
  },
});
