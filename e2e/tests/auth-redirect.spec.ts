import { expect, test } from '@playwright/test';

test('비로그인으로 마이페이지에 들어가면 로그인 후 원래 화면으로 돌아온다', async ({ page }) => {
  await page.goto('/mypage');
  await expect(page).toHaveURL(/\/login\?redirect=%2Fmypage$/);

  await page.getByLabel('이메일').fill('test@fitory.com');
  await page.getByLabel('비밀번호').fill('Test1234!');
  await page.getByRole('button', { name: '로그인' }).click();

  await expect(page).toHaveURL(/\/mypage$/);
  await expect(page.getByRole('heading', { name: '마이페이지' })).toBeVisible();
  await expect(page.getByText('test@fitory.com')).toBeVisible();
  await expect(page.getByRole('button', { name: '로그아웃' })).toBeVisible();
});

test('마이페이지의 하위 화면도 비로그인이면 로그인 화면으로 보낸다', async ({ page }) => {
  await page.goto('/mypage/addresses');
  await expect(page).toHaveURL(/\/login\?redirect=%2Fmypage%2Faddresses$/);
  await page.goto('/mypage/profile');
  await expect(page).toHaveURL(/\/login\?redirect=%2Fmypage%2Fprofile$/);
  await page.goto('/mypage/withdraw');
  await expect(page).toHaveURL(/\/login\?redirect=%2Fmypage%2Fwithdraw$/);
});

test('외부 주소가 담긴 redirect는 무시하고 메인으로 보낸다', async ({ page }) => {
  await page.goto('/login?redirect=https://evil.example.com');
  await page.getByLabel('이메일').fill('test@fitory.com');
  await page.getByLabel('비밀번호').fill('Test1234!');
  await page.getByRole('button', { name: '로그인' }).click();
  await expect(page).toHaveURL('http://localhost:8080/');
});
