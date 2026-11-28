import { defineConfig, devices } from '@playwright/test'

/**
 * E2E contra o sistema de verdade (docker compose up: web em :5183, com dados demo).
 * Outra URL: E2E_BASE_URL=http://localhost:5182 npm run e2e (Vite + backend local).
 */
export default defineConfig({
  testDir: './e2e',
  fullyParallel: true,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? 'github' : 'list',
  use: {
    baseURL: process.env.E2E_BASE_URL ?? 'http://localhost:5183',
    locale: 'pt-BR',
    trace: 'retain-on-failure',
  },
  projects: [
    { name: 'desktop', use: { ...devices['Desktop Chrome'] } },
    { name: 'mobile', use: { ...devices['Pixel 7'] } },
  ],
})
