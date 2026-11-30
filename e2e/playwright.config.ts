import { defineConfig } from '@playwright/test';

// docker compose로 띄운 전체 시스템을 nginx 주소로 호출한다
export default defineConfig({
  testDir: './tests',
  workers: 1,
  use: {
    baseURL: 'http://localhost:8080',
    browserName: 'chromium',
  },
});
