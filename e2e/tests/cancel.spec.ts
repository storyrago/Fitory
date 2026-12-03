import { expect, test, type Browser, type Page } from '@playwright/test';

const PASSWORD = 'Test1234!';

/** 화면의 로그인 양식으로 로그인한다. */
async function login(page: Page, email: string, password: string) {
  await page.goto('/login');
  await page.getByLabel('이메일').fill(email);
  await page.getByLabel('비밀번호').fill(password);
  await page.getByRole('button', { name: '로그인' }).click();
  await expect(page.getByRole('link', { name: '마이페이지' })).toBeVisible();
}

/** 새 회원으로 로그인하고 배송지를 하나 등록한다. 배송지 번호를 돌려준다. */
async function signUpAndLogin(page: Page, prefix: string): Promise<number> {
  const email = `e2e-${prefix}-${Date.now()}@fitory.com`;
  const signUp = await page.request.post('/api/members', {
    data: { email, password: PASSWORD, name: '이투이', phone: '01011112222', termsAgreed: true },
  });
  expect(signUp.status()).toBe(201);

  await login(page, email, PASSWORD);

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
  return (await address.json()).id;
}

/** 재고가 5개 이상 남은 옵션을 고른다. */
async function pickVariant(page: Page): Promise<number> {
  for (const category of ['TOP', 'OUTER', 'BOTTOM']) {
    const list = await (await page.request.get(`/api/products?category=${category}&sort=latest&page=1`)).json();
    for (const product of list.items.filter((p: { soldOut: boolean }) => !p.soldOut)) {
      const detail = await (await page.request.get(`/api/products/${product.id}`)).json();
      const stock = detail.stocks.find(
        (s: { status: string; remaining: number | null }) =>
          s.status === 'AVAILABLE' || (s.status === 'LOW' && (s.remaining ?? 0) >= 5),
      );
      if (stock) {
        return stock.variantId;
      }
    }
  }
  throw new Error('재고가 5개 이상인 옵션이 없습니다');
}

/** 새 회원으로 한 옵션을 2개 주문하고 확정될 때까지 기다린다. 주문 번호를 돌려준다. */
async function confirmedOrder(page: Page, prefix: string): Promise<number> {
  const addressId = await signUpAndLogin(page, prefix);
  const variantId = await pickVariant(page);
  const items = [{ variantId, quantity: 2 }];
  const preview = await (await page.request.post('/api/orders/preview', { data: { items } })).json();
  const placed = await page.request.post('/api/orders', {
    data: {
      requestId: crypto.randomUUID(),
      items,
      addressId,
      expectedTotalAmount: preview.totalAmount,
      fromCart: false,
    },
  });
  expect(placed.ok()).toBeTruthy();
  const { orderId } = await placed.json();
  await expect
    .poll(async () => (await (await page.request.get(`/api/orders/${orderId}`)).json()).status, { timeout: 30_000 })
    .toBe('CONFIRMED');
  return orderId;
}

function adminAccount(): { email: string; password: string } {
  const email = process.env.ADMIN_EMAIL;
  const password = process.env.ADMIN_PASSWORD;
  if (!email || !password) {
    throw new Error('ADMIN_EMAIL, ADMIN_PASSWORD 환경 변수가 필요합니다 (./scripts/e2e-cancel.sh로 실행)');
  }
  return { email, password };
}

/** 새 브라우저 문맥에서 관리자로 로그인한다. */
async function adminPage(browser: Browser, baseURL: string | undefined): Promise<Page> {
  const context = await browser.newContext({ baseURL });
  const page = await context.newPage();
  const { email, password } = adminAccount();
  await login(page, email, password);
  return page;
}

/** 관리자 취소 관리 화면에서 그 주문의 대기 중인 신청 항목을 연다. 오래된 순 목록이므로 그 항목이 있는 쪽으로 간다. */
async function openRequestedItem(admin: Page, orderId: number) {
  const first = await (await admin.request.get('/api/admin/cancellations?status=REQUESTED&page=1')).json();
  let page = 1;
  for (let p = 1; p <= first.totalPages; p++) {
    const result = await (await admin.request.get(`/api/admin/cancellations?status=REQUESTED&page=${p}`)).json();
    if (result.items.some((c: { orderId: number }) => c.orderId === orderId)) {
      page = p;
      break;
    }
  }
  await admin.goto(`/admin/cancellations?status=REQUESTED&page=${page}`);
  const item = admin
    .getByRole('list', { name: '취소 신청' })
    .getByRole('listitem')
    .filter({ hasText: new RegExp(`주문 ${orderId} /`) });
  await expect(item).toHaveCount(1);
  return item;
}

/** 주문 상세에서 한 개를 취소 신청하고 상세로 돌아온다. */
async function requestCancel(page: Page, orderId: number, reason: string, detail?: string) {
  await page.goto(`/mypage/orders/${orderId}`);
  await page.getByRole('link', { name: '취소 신청' }).click();
  await expect(page).toHaveURL(new RegExp(`/mypage/orders/${orderId}/cancel$`));

  await page.getByLabel(/취소 수량$/).first().selectOption('1');
  await page.getByLabel('취소 사유').selectOption({ label: reason });
  if (detail !== undefined) {
    await page.getByLabel('사유 입력').fill(detail);
  }
  await expect(page.getByRole('region', { name: '환불 예정' })).toContainText('환불 예정액');
  await page.getByRole('button', { name: '취소 신청하기' }).click();

  await expect(page).toHaveURL(new RegExp(`/mypage/orders/${orderId}$`));
  await expect(page.getByRole('list', { name: '취소 내역' })).toContainText('신청됨');
}

test('취소를 신청하고 관리자가 승인하면 취소가 완료되고 주문내역에 부분 취소로 보인다 @cancel', async ({
  page,
  browser,
  baseURL,
}) => {
  const orderId = await confirmedOrder(page, 'cancel-approve');
  await requestCancel(page, orderId, '단순 변심');

  const admin = await adminPage(browser, baseURL);
  const item = await openRequestedItem(admin, orderId);
  await item.getByRole('button', { name: '승인' }).click();
  await expect(item).toHaveCount(0);
  await admin.context().close();

  await page.goto(`/mypage/orders/${orderId}`);
  await expect(page.getByRole('list', { name: '취소 내역' })).toContainText('취소 완료', { timeout: 30_000 });

  await page.goto('/mypage/orders');
  await expect(
    page.getByRole('list', { name: '주문내역' }).getByRole('listitem').filter({ has: page.locator(`a[href="/mypage/orders/${orderId}"]`) }),
  ).toContainText('부분 취소');
});

test('승인 전에 신청을 철회하면 철회함이 보이고 다시 신청할 수 있다 @cancel', async ({ page }) => {
  const orderId = await confirmedOrder(page, 'cancel-withdraw');
  await requestCancel(page, orderId, '단순 변심');

  await page.getByRole('button', { name: '신청 철회' }).click();

  await expect(page.getByRole('list', { name: '취소 내역' })).toContainText('철회함');
  await expect(page.getByRole('link', { name: '취소 신청' })).toBeVisible();
});

test('관리자가 사유를 적어 거절하면 고객 상세에 거절 사유가 보인다 @cancel', async ({ page, browser, baseURL }) => {
  const orderId = await confirmedOrder(page, 'cancel-reject');
  await requestCancel(page, orderId, '기타', '선물용');

  const admin = await adminPage(browser, baseURL);
  const item = await openRequestedItem(admin, orderId);
  await item.getByRole('button', { name: '거절', exact: true }).click();
  await item.getByLabel('거절 사유').fill('이미 출고 준비 중입니다');
  await item.getByRole('button', { name: '거절하기' }).click();
  await expect(item).toHaveCount(0);
  await admin.context().close();

  await page.goto(`/mypage/orders/${orderId}`);
  const history = page.getByRole('list', { name: '취소 내역' });
  await expect(history).toContainText('거절됨');
  await expect(history).toContainText('거절 사유: 이미 출고 준비 중입니다');
});

test('일반 회원은 관리자 화면에 들어갈 수 없고 관리자만 관리자 메뉴를 본다 @cancel', async ({ page, browser, baseURL }) => {
  await signUpAndLogin(page, 'cancel-not-admin');
  await expect(page.getByRole('link', { name: '관리자', exact: true })).toHaveCount(0);

  await page.goto('/admin/cancellations');
  await expect(page).toHaveURL(/\/$/);
  await expect(page.getByRole('link', { name: '관리자', exact: true })).toHaveCount(0);

  const admin = await adminPage(browser, baseURL);
  await expect(admin.getByRole('link', { name: '관리자', exact: true })).toBeVisible();
  await admin.context().close();
});
