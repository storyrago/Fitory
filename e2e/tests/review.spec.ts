import { expect, test, type Page } from '@playwright/test';

const PASSWORD = 'Test1234!';

/** 실행마다 다른 글. 같은 상품에 이전 실행의 후기가 쌓여 있어도 이번 카드만 고른다. */
function uniqueText(): string {
  return `화면 흐름 테스트로 남기는 후기 ${Date.now()}`;
}

type Line = { orderLineId: number; productId: number; brandName: string; productName: string; sizeLabel: string };

/** 새 회원(이름 이투이)으로 로그인하고 배송지 번호를 돌려준다. */
async function signUpAndLogin(page: Page, prefix: string): Promise<number> {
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
      label: '집', recipient: '이투이', phone: '01011112222', zipcode: '04524',
      address1: '서울시 중구 세종대로 110', address2: '101호',
    },
  });
  expect(address.ok()).toBeTruthy();
  return (await address.json()).id;
}

/** 재고가 있는 상의 옵션 하나를 1개 주문하고 확정될 때까지 기다린다. */
async function confirmedOrder(page: Page, prefix: string): Promise<{ orderId: number; line: Line }> {
  const addressId = await signUpAndLogin(page, prefix);
  const list = await (await page.request.get('/api/products?category=TOP&sort=latest&page=1')).json();
  let variantId: number | undefined;
  for (const product of list.items.filter((p: { soldOut: boolean }) => !p.soldOut)) {
    const detail = await (await page.request.get(`/api/products/${product.id}`)).json();
    const stock = detail.stocks.find((s: { status: string }) => s.status !== 'SOLD_OUT');
    if (stock) {
      variantId = stock.variantId;
      break;
    }
  }
  expect(variantId).toBeTruthy();
  const items = [{ variantId, quantity: 1 }];
  const preview = await (await page.request.post('/api/orders/preview', { data: { items } })).json();
  const placed = await page.request.post('/api/orders', {
    data: { requestId: crypto.randomUUID(), items, addressId, expectedTotalAmount: preview.totalAmount, fromCart: false },
  });
  expect(placed.ok()).toBeTruthy();
  const { orderId } = await placed.json();
  await expect
    .poll(async () => (await (await page.request.get(`/api/orders/${orderId}`)).json()).status, { timeout: 30_000 })
    .toBe('CONFIRMED');
  const order = await (await page.request.get(`/api/orders/${orderId}`)).json();
  return { orderId, line: order.lines[0] };
}

/** 확정 이벤트가 review에 닿아 줄이 WRITABLE이 될 때까지 기다린다. */
async function waitWritable(page: Page, orderId: number) {
  await expect
    .poll(async () => {
      const res = await page.request.get(`/api/reviews/orders/${orderId}`);
      return res.ok() ? (await res.json())[0]?.status : undefined;
    }, { timeout: 30_000 })
    .toBe('WRITABLE');
}

async function writeReview(page: Page, orderId: number, text: string, fit?: string, photo?: Buffer) {
  await page.goto(`/mypage/orders/${orderId}`);
  await page.getByRole('list', { name: '후기' }).getByRole('link', { name: '후기 쓰기' }).click();
  await expect(page).toHaveURL(/\/mypage\/reviews\/new\?/);
  await page.getByRole('button', { name: '별점 5점' }).click();
  await page.getByLabel('후기', { exact: true }).fill(text);
  if (fit) {
    await page.getByRole('button', { name: fit }).click();
  }
  if (photo) {
    await page.getByLabel(/^사진/).setInputFiles({ name: 'photo.png', mimeType: 'image/png', buffer: photo });
    await expect(page.getByRole('list', { name: '고른 사진' }).getByRole('img')).toHaveCount(1);
  }
  await page.getByRole('button', { name: '저장' }).click();
  await expect(page).toHaveURL(new RegExp(`/mypage/orders/${orderId}$`));
  await expect(page.getByRole('list', { name: '후기' }).getByRole('link', { name: '후기 수정' })).toBeVisible();
}

/** 1×1 투명 PNG. */
const PNG = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII=',
  'base64',
);

test('후기를 쓰면 상품 상세와 사이즈 핏 표시에 보이고, 지운 뒤 다시 쓸 수 있다 @review', async ({ page }) => {
  test.setTimeout(120_000);
  const { orderId, line } = await confirmedOrder(page, 'review');
  await waitWritable(page, orderId);
  const text = uniqueText();

  await writeReview(page, orderId, text, '잘 맞음');

  await page.goto(`/products/${line.productId}`);
  const card = page.getByRole('article', { name: '이*이 후기' }).filter({ hasText: text });
  await expect(card).toBeVisible();
  await expect(card).toContainText(line.sizeLabel);
  await expect(card).toContainText('잘 맞음');

  // 후기에서 고른 핏이 Kafka를 거쳐 size의 핏 표시로 간다
  const group = page.getByRole('group', { name: `${line.brandName} ${line.productName} (${line.sizeLabel}) 핏 표시` });
  await expect(async () => {
    await page.goto('/mypage/size');
    await expect(group.getByRole('button', { name: '잘 맞음' })).toHaveAttribute('aria-pressed', 'true', { timeout: 1000 });
  }).toPass({ timeout: 30_000 });

  await page.goto(`/mypage/orders/${orderId}`);
  await page.getByRole('list', { name: '후기' }).getByRole('link', { name: '후기 수정' }).click();
  // 주문 상세의 "후기" 목록도 같은 이름이라, 수정 화면으로 넘어간 뒤에 글 입력란을 찾는다
  await expect(page).toHaveURL(/\/mypage\/reviews\/\d+\/edit$/);
  await expect(page.getByLabel('후기', { exact: true })).toHaveValue(text);
  await page.getByRole('button', { name: '삭제' }).click();
  await expect(page).toHaveURL(new RegExp(`/mypage/orders/${orderId}$`));
  await expect(page.getByRole('list', { name: '후기' }).getByRole('link', { name: '후기 쓰기' })).toBeVisible();

  await writeReview(page, orderId, uniqueText());
  await page.goto('/mypage/reviews');
  await expect(page.getByRole('list', { name: '내 후기' })).toContainText(line.productName);
});

test('사진을 붙인 후기는 상품 상세에서 사진을 크게 볼 수 있다 @review', async ({ page }) => {
  test.setTimeout(120_000);
  const { orderId, line } = await confirmedOrder(page, 'review-photo');
  const probe = await page.request.post('/api/reviews/photo-uploads', { data: { contentType: 'image/png', size: PNG.length } });
  test.skip(probe.status() === 503, 'R2 설정이 없어 사진 테스트를 건너뜁니다');
  await waitWritable(page, orderId);

  const text = uniqueText();

  await writeReview(page, orderId, text, undefined, PNG);

  await page.goto(`/products/${line.productId}`);
  const card = page.getByRole('article', { name: '이*이 후기' }).filter({ hasText: text });
  await card.getByRole('button', { name: '사진 1 크게 보기' }).click();
  await expect(page.getByRole('dialog', { name: '사진 크게 보기' })).toBeVisible();
  await page.getByRole('button', { name: '닫기' }).click();
  await expect(page.getByRole('dialog', { name: '사진 크게 보기' })).toHaveCount(0);
});
