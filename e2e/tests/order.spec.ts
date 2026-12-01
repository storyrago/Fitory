import { expect, test, type Page } from '@playwright/test';

const PASSWORD = 'Test1234!';

/** 새 회원으로 로그인하고 배송지를 하나 등록한다. */
async function signUpAndLogin(page: Page, prefix: string) {
  const email = `e2e-${prefix}-${Date.now()}@fitory.com`;
  const signUp = await page.request.post('/api/members', {
    data: { email, password: PASSWORD, name: '이투이', phone: '01011112222', termsAgreed: true },
  });
  expect(signUp.status()).toBe(201);

  await page.goto('/login');
  await page.getByLabel('이메일').fill(email);
  await page.getByLabel('비밀번호').fill(PASSWORD);
  await page.getByRole('button', { name: '로그인' }).click();
  await expect(page.getByRole('link', { name: '마이페이지' })).toBeVisible();

  const address = await page.request.post('/api/members/me/addresses', {
    data: {
      label: '집',
      recipient: '이투이',
      phone: '01011112222',
      zipcode: '04524',
      address1: '서울시 중구 세종대로 110',
      address2: '101호',
    },
  });
  expect(address.ok()).toBeTruthy();
}

/** 재고가 있는 상품과 품절이 아닌 사이즈를 고른다. */
async function pickProduct(page: Page): Promise<{ id: number; name: string; sizeLabel: string }> {
  const list = await (await page.request.get('/api/products?category=TOP&sort=latest&page=1')).json();
  const product = list.items.find((p: { soldOut: boolean }) => !p.soldOut);
  expect(product).toBeTruthy();
  const detail = await (await page.request.get(`/api/products/${product.id}`)).json();
  const stock = detail.stocks.find((s: { status: string }) => s.status !== 'SOLD_OUT');
  expect(stock).toBeTruthy();
  return { id: product.id, name: detail.name, sizeLabel: stock.label };
}

/** 상품 상세에서 장바구니에 담고, 장바구니에서 주문해 처리 중 화면까지 간다. */
async function orderFromCart(page: Page, product: { id: number; name: string; sizeLabel: string }) {
  await page.goto(`/products/${product.id}`);
  await page.getByLabel('사이즈', { exact: true }).selectOption({ label: product.sizeLabel });
  await page.getByRole('button', { name: '장바구니 담기' }).click();
  await expect(page.getByText('장바구니에 담았습니다.')).toBeVisible();

  await page.getByRole('link', { name: '장바구니' }).click();
  await expect(page).toHaveURL(/\/cart$/);
  const cart = page.getByRole('list', { name: '장바구니' }).getByRole('listitem');
  await expect(cart).toHaveCount(1);
  await expect(cart.first()).toContainText(product.name);
  await page.getByRole('button', { name: '선택 상품 주문하기' }).click();

  await expect(page).toHaveURL(/\/checkout\?items=.+&from=cart$/);
  // 기본 배송지가 처음부터 선택되어 있다
  await expect(page.getByRole('radiogroup', { name: '배송지' }).getByRole('radio')).toBeChecked();
  await expect(page.getByText('결제 금액')).toBeVisible();
  await page.getByRole('button', { name: '결제하기' }).click();

  await expect(page).toHaveURL(/\/orders\/\d+\/processing$/);
}

test('장바구니에서 주문하면 주문이 완료되고 장바구니가 빈다 @confirm', async ({ page }) => {
  await signUpAndLogin(page, 'order-confirm');
  const product = await pickProduct(page);
  await orderFromCart(page, product);

  await expect(page.getByText('주문이 완료되었습니다.')).toBeVisible({ timeout: 30_000 });

  await page.goto('/cart');
  await expect(page.getByText('장바구니가 비어 있습니다.')).toBeVisible();
});

test('결제가 거절되면 거절 문구가 나오고 장바구니에 품목이 남는다 @declined', async ({ page }) => {
  await signUpAndLogin(page, 'order-declined');
  const product = await pickProduct(page);
  await orderFromCart(page, product);

  await expect(page.getByText('결제가 거절되었습니다')).toBeVisible({ timeout: 30_000 });

  await page.goto('/cart');
  const cart = page.getByRole('list', { name: '장바구니' }).getByRole('listitem');
  await expect(cart).toHaveCount(1);
  await expect(cart.first()).toContainText(product.name);
});
