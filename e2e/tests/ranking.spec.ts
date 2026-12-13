import { expect, test, type Page } from '@playwright/test';

const PASSWORD = 'Test1234!';

type Card = { id: number; name: string };
type BestPage = { items: { rank: number; product: Card }[] };

/** 새 회원으로 로그인한다. 조회 기록이 비어 있는 회원이 필요하다. */
async function signUpAndLogin(page: Page): Promise<void> {
  const email = `e2e-ranking-${Date.now()}@fitory.com`;
  const signUp = await page.request.post('/api/members', {
    data: { email, password: PASSWORD, name: '이투이', phone: '01011112222', termsAgreed: true },
  });
  expect(signUp.status()).toBe(201);
  await page.goto('/login');
  await page.getByLabel('이메일').fill(email);
  await page.getByLabel('비밀번호').fill(PASSWORD);
  await page.getByRole('button', { name: '로그인' }).click();
  await expect(page.getByRole('link', { name: '마이페이지' })).toBeVisible();
}

async function cardNames(page: Page): Promise<string[]> {
  return page.locator('.product-card .name').allTextContents();
}

test('베스트는 판매량 순서이고 카테고리와 세부 유형으로 거른다', async ({ page, request }) => {
  await page.goto('/');
  await page.getByRole('navigation', { name: '둘러보기' }).getByRole('link', { name: '베스트' }).click();
  await expect(page).toHaveURL(/\/best$/);
  const all: BestPage = await (await request.get('/api/rankings')).json();
  expect(all.items.length).toBe(20);
  expect(await cardNames(page)).toEqual(all.items.map((i) => i.product.name));
  await expect(page.locator('.product-card .rank').first()).toHaveText('1');

  // 상품 목록의 판매량순과 같은 순서다(둘 다 최근 30일 판매량, 같으면 번호순)
  const top: BestPage = await (await request.get('/api/rankings?category=TOP')).json();
  const list = await (await request.get('/api/products?category=TOP&sort=sales_desc&page=1')).json();
  expect(top.items.map((i) => i.product.id)).toEqual(list.items.map((i: Card) => i.id));

  await page.getByRole('navigation', { name: '베스트 카테고리' }).getByRole('link', { name: '아우터' }).click();
  await expect(page).toHaveURL(/\/best\?category=OUTER$/);
  await page.getByRole('navigation', { name: '세부 유형' }).getByRole('link', { name: '코트' }).click();
  await expect(page).toHaveURL(/\/best\?category=OUTER&subType=COAT$/);
  const coats: BestPage = await (await request.get('/api/rankings?category=OUTER&subType=COAT')).json();
  expect(await cardNames(page)).toEqual(coats.items.map((i) => i.product.name));
});

test('상품을 본 회원의 이건 어때요?에 그 세부 유형 구역이 나오고 판매량 1위는 빠진다', async ({ page, request }) => {
  await signUpAndLogin(page);
  const coats: BestPage = await (await request.get('/api/rankings?category=OUTER&subType=COAT')).json();
  const topSeller = coats.items[0].product;

  // 판매량 1위가 아닌 코트 세 개를 연다
  for (const item of coats.items.slice(1, 4)) {
    const recorded = page.waitForResponse(
      (r) => r.url().endsWith('/api/rankings/views') && r.request().method() === 'POST',
    );
    await page.goto(`/products/${item.product.id}`);
    expect((await recorded).status()).toBe(204);
  }

  await page.getByRole('navigation', { name: '둘러보기' }).getByRole('link', { name: '이건 어때요?' }).click();
  await expect(page).toHaveURL(/\/picks$/);
  await expect(page.getByText('많이 팔린 상품은 빼고, 평이 좋은 상품과 새 상품을 골랐어요.')).toBeVisible();
  await expect(page.getByText('취향에 맞춰 드려요')).toHaveCount(0);
  const section = page.getByRole('region', { name: '코트를 자주 보셔서' });
  await expect(section).toBeVisible();
  await expect(section.locator('.product-card').first()).toBeVisible();
  await expect(section.locator(`a[href="/products/${topSeller.id}"]`)).toHaveCount(0);
});

test('비로그인은 카테고리마다 많이 찾는 세부 유형 구역과 로그인 안내가 보인다', async ({ page }) => {
  await page.goto('/picks');
  await expect(page.getByText('로그인하고 상품을 둘러보면 취향에 맞춰 드려요')).toBeVisible();
  for (const name of ['상의', '아우터', '하의']) {
    await expect(page.getByRole('heading', { level: 2, name: new RegExp(`^${name}에서 많이 찾는 `) })).toBeVisible();
  }
});

test('상품 목록을 판매량순으로 정렬한다', async ({ page, request }) => {
  await page.goto('/products?category=TOP&sort=latest&page=1');
  await page.getByRole('navigation', { name: '정렬' }).getByRole('link', { name: '판매량순' }).click();
  await expect(page).toHaveURL(/category=TOP&sort=sales_desc&page=1$/);
  const api = await (await request.get('/api/products?category=TOP&sort=sales_desc&page=1')).json();
  expect(await cardNames(page)).toEqual(api.items.map((i: Card) => i.name));
});
