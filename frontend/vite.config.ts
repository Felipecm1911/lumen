/// <reference types="vitest/config" />
import path from 'node:path'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: { alias: { '@': path.resolve(import.meta.dirname, 'src') } },
  server: {
    port: 5182,
    strictPort: true, // 5173 e 5180 são de outros projetos
    // mesma origem para o cookie de sessão e o CSRF: o navegador só fala com o Vite
    proxy: { '/api': 'http://localhost:8082' },
  },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: ['./src/test/setup.ts'],
    include: ['src/**/*.test.{ts,tsx}'],
    coverage: { include: ['src/**/*.{ts,tsx}'], exclude: ['src/**/*.test.*', 'src/test/**'], reporter: ['text-summary', 'lcov'] },
  },
})
