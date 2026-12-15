import { expect, test } from '@playwright/test';

test('메인 화면에 카테고리 메뉴와 카테고리별 신상품이 보인다', async ({ page }) => {
  await page.goto('/');

  const nav = page.getByRole('navigation', { name: '카테고리' });
  for (const name of ['상의', '아우터', '하의']) {
    await expect(nav.getByRole('link', { name })).toBeVisible();
  }
  await expect(page.getByRole('link', { name: '로그인' })).toBeVisible();
  await expect(page.getByRole('link', { name: '회원가입' })).toBeVisible();
  for (const name of ['상의', '아우터', '하의']) {
    await expect(page.getByRole('heading', { name: `${name} 신상품` })).toBeVisible();
  }
  await expect(page.locator('.product-card')).toHaveCount(15); // 피그마 홈처럼 카테고리마다 5개
});

test('없는 주소에는 찾을 수 없습니다 화면이 나온다', async ({ page }) => {
  await page.goto('/no-such-page');
  await expect(page.getByRole('heading', { name: '찾을 수 없습니다' })).toBeVisible();
  await page.getByRole('link', { name: '메인으로' }).click();
  await expect(page).toHaveURL('http://localhost:8080/');
});
