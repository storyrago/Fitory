import { expect, test, type Page } from '@playwright/test';

const PASSWORD = 'Test1234!';

function item(page: Page, label: string) {
  return page.getByRole('list', { name: '배송지 목록' }).getByRole('listitem')
    .filter({ has: page.getByText(label, { exact: true }) });
}

async function addAddress(page: Page, label: string) {
  await page.getByLabel('배송지명').fill(label);
  await page.getByLabel('수령인').fill('이투이');
  await page.getByLabel('연락처').fill('01011112222');
  await page.getByLabel('우편번호').fill('04524');
  await page.getByLabel('주소', { exact: true }).fill('서울시 중구 세종대로 110');
  await page.getByLabel('상세주소').fill('101호');
  await page.getByRole('button', { name: '배송지 추가' }).click();
  await expect(item(page, label)).toBeVisible();
}

test('배송지를 추가하고 기본 지정과 자동 승격을 확인한 뒤 탈퇴한다', async ({ page, request }) => {
  const email = `e2e-address-${Date.now()}@fitory.com`;
  const signUp = await request.post('/api/members', {
    data: { email, password: PASSWORD, name: '이투이', phone: '01011112222', termsAgreed: true },
  });
  expect(signUp.status()).toBe(201);

  await page.goto('/mypage/addresses');
  await page.getByLabel('이메일').fill(email);
  await page.getByLabel('비밀번호').fill(PASSWORD);
  await page.getByRole('button', { name: '로그인' }).click();
  await expect(page).toHaveURL(/\/mypage\/addresses$/);

  // 첫 배송지는 자동으로 기본 배송지가 된다
  await addAddress(page, '집');
  await expect(item(page, '집')).toContainText('기본 배송지');
  await addAddress(page, '회사');
  await expect(item(page, '회사')).not.toContainText('기본 배송지');

  // 다른 배송지를 기본으로 지정하면 기존 지정이 해제된다
  await item(page, '회사').getByRole('button', { name: '기본으로 지정' }).click();
  await expect(item(page, '회사')).toContainText('기본 배송지');
  await expect(item(page, '집')).not.toContainText('기본 배송지');

  // 입력값 오류는 입력란 아래에 나온다
  await page.getByLabel('배송지명').fill('오류');
  await page.getByLabel('연락처').fill('abc');
  await page.getByRole('button', { name: '배송지 추가' }).click();
  await expect(page.getByText('연락처는 숫자 10~11자리여야 합니다.')).toBeVisible();

  // 기본 배송지를 삭제하면 남은 것 중 가장 최근 것이 기본이 된다
  await addAddress(page, '본가');
  await item(page, '회사').getByRole('button', { name: '삭제' }).click();
  await expect(item(page, '회사')).toHaveCount(0);
  await expect(item(page, '본가')).toContainText('기본 배송지');
  await expect(item(page, '집')).not.toContainText('기본 배송지');

  // 수정
  await item(page, '집').getByRole('button', { name: '수정' }).click();
  await page.getByLabel('배송지명').fill('우리집');
  await page.getByRole('button', { name: '수정 저장' }).click();
  await expect(item(page, '우리집')).toBeVisible();

  // 탈퇴하면 같은 계정으로 로그인할 수 없다
  await page.goto('/mypage/withdraw');
  await page.getByLabel('현재 비밀번호').fill('Wrong1234!');
  await page.getByRole('button', { name: '탈퇴하기' }).click();
  await expect(page.getByText('현재 비밀번호가 올바르지 않습니다.')).toBeVisible();
  await page.getByLabel('현재 비밀번호').fill(PASSWORD);
  await page.getByRole('button', { name: '탈퇴하기' }).click();
  await expect(page).toHaveURL('http://localhost:8080/');
  await expect(page.getByRole('link', { name: '로그인' })).toBeVisible();

  await page.goto('/login');
  await page.getByLabel('이메일').fill(email);
  await page.getByLabel('비밀번호').fill(PASSWORD);
  await page.getByRole('button', { name: '로그인' }).click();
  await expect(page.getByText('이메일 또는 비밀번호가 올바르지 않습니다.')).toBeVisible();
});

test('회원정보를 수정하면 마이페이지에 반영된다', async ({ page, request }) => {
  const email = `e2e-profile-${Date.now()}@fitory.com`;
  await request.post('/api/members', {
    data: { email, password: PASSWORD, name: '이투이', phone: '01011112222', termsAgreed: true },
  });
  await page.goto('/mypage/profile');
  await page.getByLabel('이메일').fill(email);
  await page.getByLabel('비밀번호').fill(PASSWORD);
  await page.getByRole('button', { name: '로그인' }).click();
  await expect(page).toHaveURL(/\/mypage\/profile$/);

  // 초기값이 채워져 있다
  await expect(page.getByLabel('이름')).toHaveValue('이투이');
  await page.getByLabel('이름').fill('김수정');
  await page.getByLabel('현재 비밀번호').fill(PASSWORD);
  await page.getByRole('button', { name: '저장' }).click();
  await expect(page.getByText('회원정보를 수정했습니다.')).toBeVisible();

  await page.goto('/mypage');
  await expect(page.getByText('김수정님')).toBeVisible();
});
