import { randomBytes } from 'node:crypto'
import path from 'node:path'
import process from 'node:process'
import { fileURLToPath } from 'node:url'
import { defineConfig } from '@playwright/test'

const frontendRoot = path.dirname(fileURLToPath(import.meta.url))
const backendRoot = path.resolve(frontendRoot, '../backend')
const jwtSecret = process.env.JWT_SECRET || randomBytes(32).toString('base64')
const seedPassword = process.env.SKILLNEX_DEV_SEED_PASSWORD || randomBytes(24).toString('base64url')
process.env.SKILLNEX_DEV_SEED_PASSWORD = seedPassword

export default defineConfig({
  testDir: './e2e',
  testMatch: '**/real-backend.spec.js',
  use: {
    baseURL: 'http://127.0.0.1:4174',
    channel: 'chrome',
    headless: true,
    trace: 'retain-on-failure',
  },
  webServer: [
    {
      command: 'mvn spring-boot:run',
      cwd: backendRoot,
      url: 'http://127.0.0.1:8080/actuator/health',
      reuseExistingServer: !process.env.CI,
      timeout: 120_000,
      env: {
        ...process.env,
        CORS_ALLOWED_ORIGINS: 'http://127.0.0.1:4174',
        JWT_SECRET: jwtSecret,
        SKILLNEX_DEV_SEED_PASSWORD: seedPassword,
        PORT: '8080',
        SPRING_PROFILES_ACTIVE: 'dev',
      },
    },
    {
      command: 'npm run dev -- --host 127.0.0.1 --port 4174 --strictPort',
      cwd: frontendRoot,
      url: 'http://127.0.0.1:4174/login',
      reuseExistingServer: !process.env.CI,
      timeout: 30_000,
      env: {
        ...process.env,
        VITE_API_BASE_URL: 'http://127.0.0.1:8080',
      },
    },
  ],
})
