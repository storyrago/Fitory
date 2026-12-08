import { expect, test } from '@playwright/test';

test('중복 이메일 오류를 본 뒤 새 이메일로 가입하고, 평소 사이즈를 건너뛴 뒤 다시 로그인한다', async ({ page }) => {
  const email = `e2e-signup-${Date.now()}@fitory.com`;
  await page.goto('/signup');

  // 입력할 때마다 비밀번호 조건과 확인란 일치 여부를 보여 준다
  await page.getByLabel('비밀번호', { exact: true }).fill('abc');
  await expect(page.getByText('8자 이상 64자 이하')).not.toHaveClass(/ok/);
  await page.getByLabel('비밀번호', { exact: true }).fill('Test1234!');
  await expect(page.getByText('8자 이상 64자 이하')).toHaveClass(/ok/);
  await expect(page.getByText('특수문자 포함')).toHaveClass(/ok/);
  await page.getByLabel('비밀번호 확인').fill('Test1234?');
  await expect(page.getByText('비밀번호가 일치하지 않습니다.')).toBeVisible();
  await page.getByLabel('비밀번호 확인').fill('Test1234!');
  await expect(page.getByText('비밀번호가 일치하지 않습니다.')).toHaveCount(0);

  await page.getByLabel('이메일').fill('test@fitory.com');
  await page.getByLabel('이름').fill('이투이');
  await page.getByLabel('휴대폰 번호').fill('01011112222');
  await page.getByLabel('약관에 동의합니다').check();
  await page.getByRole('button', { name: '가입하기' }).click();
  await expect(page.getByText('이미 가입된 이메일입니다.')).toBeVisible();

  await page.getByLabel('이메일').fill(email);
  await expect(page.getByText('이미 가입된 이메일입니다.')).toHaveCount(0);
  await page.getByRole('button', { name: '중복 확인' }).click();
  await expect(page.getByText('사용할 수 있는 이메일입니다.')).toBeVisible();
  await page.getByRole('button', { name: '가입하기' }).click();

  // 가입하면 바로 로그인되어 평소 사이즈 입력으로 간다
  await expect(page).toHaveURL(/\/onboarding\/size\?next=%2F$/);
  await page.getByRole('button', { name: '건너뛰기' }).click();
  await expect(page).toHaveURL('http://localhost:8080/');
  await expect(page.getByRole('link', { name: '마이페이지' })).toBeVisible();

  await page.getByRole('button', { name: '로그아웃' }).click();
  await expect(page.getByRole('link', { name: '로그인' })).toBeVisible();

  await page.goto('/login');
  await page.getByLabel('이메일').fill(email);
  await page.getByLabel('비밀번호').fill('Test1234!');
  await page.getByRole('button', { name: '로그인' }).click();
  await expect(page).toHaveURL('http://localhost:8080/');
  await expect(page.getByRole('link', { name: '마이페이지' })).toBeVisible();
});

test('틀린 비밀번호로 로그인하면 안내 문구가 나온다', async ({ page }) => {
  await page.goto('/login');
  await page.getByLabel('이메일').fill('test@fitory.com');
  await page.getByLabel('비밀번호').fill('Wrong1234!');
  await page.getByRole('button', { name: '로그인' }).click();
  await expect(page.getByText('이메일 또는 비밀번호가 올바르지 않습니다.')).toBeVisible();
  await expect(page).toHaveURL(/\/login$/);
});
