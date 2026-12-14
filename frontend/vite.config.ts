import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

// Em desenvolvimento, a API e acessada por proxy para manter a mesma origem da producao.
const api = process.env.ERP_API ?? 'http://localhost';

export default defineConfig({
  plugins: [react()],
  server: { port: 5173, proxy: { '/api': { target: api, changeOrigin: true } } },
  test: {
    environment: 'jsdom',
    setupFiles: ['src/testes/preparo.ts'],
  },
});
