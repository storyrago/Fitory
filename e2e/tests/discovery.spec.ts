import { expect, test, type Page } from '@playwright/test';

const PASSWORD = 'Test1234!';

type Item = { id: number; name: string; wishCount: number };
type List = { items: Item[] };

async function signUp(page: Page): Promise<string> {
  const email = `e2e-discovery-${Date.now()}@fitory.com`;
  const res = await page.request.post('/api/members', {
    data: { email, password: PASSWORD, name: '이투이', phone: '01011112222', termsAgreed: true },
  });
  expect(res.status()).toBe(201);
  return email;
}

async function fillLogin(page: Page, email: string): Promise<void> {
  await page.getByLabel('이메일').fill(email);
  await page.getByLabel('비밀번호').fill(PASSWORD);
  await page.getByRole('button', { name: '로그인' }).click();
}

async function signUpAndLogin(page: Page): Promise<void> {
  const email = await signUp(page);
  await page.goto('/login');
  await fillLogin(page, email);
  await expect(page.getByRole('link', { name: '마이페이지' })).toBeVisible();
}

async function cardNames(page: Page): Promise<string[]> {
  return page.locator('.product-card .name').allTextContents();
}

async function apiNames(page: Page, query: string): Promise<string[]> {
  const list: List = await (await page.request.get(`/api/products?${query}`)).json();
  return list.items.map((i) => i.name);
}

test('상단 검색창으로 찾고 정렬을 바꾼다', async ({ page }) => {
  await page.goto('/');
  await page.getByLabel('검색어').fill('셔츠');
  await page.getByLabel('검색어').press('Enter');
  await page.waitForURL(/\/search\?/);
  expect(new URL(page.url()).searchParams.get('q')).toBe('셔츠');

  const relevance = await apiNames(page, `q=${encodeURIComponent('셔츠')}&sort=relevance&page=1`);
  expect(relevance.length).toBeGreaterThan(0);
  expect(await cardNames(page)).toEqual(relevance);

  await page.getByRole('navigation', { name: '정렬' }).getByRole('link', { name: '낮은 가격순' }).click();
  await expect(page).toHaveURL(/sort=price_asc/);
  expect(await cardNames(page)).toEqual(await apiNames(page, `q=${encodeURIComponent('셔츠')}&sort=price_asc&page=1`));

  await page.getByRole('navigation', { name: '검색 카테고리' }).getByRole('link', { name: '상의' }).click();
  await expect(page).toHaveURL(/category=TOP/);
  expect(await cardNames(page))
    .toEqual(await apiNames(page, `q=${encodeURIComponent('셔츠')}&category=TOP&sort=price_asc&page=1`));
});

test('붙여 쓴 검색어도 띄어 쓴 검색어와 같은 상품을 찾는다', async ({ page }) => {
  const search = async (text: string): Promise<{ totalCount: number; ids: number[] }> => {
    const res = await page.request.get(`/api/products?q=${encodeURIComponent(text)}&page=1`);
    expect(res.status()).toBe(200);
    const list: List & { totalCount: number } = await res.json();
    return { totalCount: list.totalCount, ids: list.items.map((i) => i.id) };
  };

  const joined = await search('린넨셔츠');
  expect(joined.totalCount).toBeGreaterThan(0);
  expect(joined).toEqual(await search('린넨 셔츠'));
});

test('카드의 브랜드명을 누르면 그 브랜드 상품만 보고 브랜드 안에서 검색하고 탭을 바꾼다', async ({ page }) => {
  await page.goto('/products?category=TOP&sort=latest&page=1');
  const card = page.locator('.product-card').first();
  const brandName = (await card.locator('.brand').textContent())!;
  await card.locator('.brand a').click();
  await page.waitForURL(/\/brands\/\d+/);
  const brandId = page.url().match(/\/brands\/(\d+)/)![1];
  await expect(page.getByRole('heading', { level: 1 })).toHaveText(brandName);

  const all = await apiNames(page, `brandId=${brandId}&sort=latest&page=1`);
  expect(await cardNames(page)).toEqual(all);
  for (const b of await page.locator('.product-card .brand').allTextContents()) {
    expect(b).toBe(brandName);
  }

  const term = all[0].split(' ')[0];
  await page.getByLabel('브랜드 안에서 검색').fill(term);
  await page.getByLabel('브랜드 안에서 검색').press('Enter');
  await page.waitForURL(/[?&]q=/);
  const q = encodeURIComponent(term);
  expect(await cardNames(page)).toEqual(await apiNames(page, `brandId=${brandId}&q=${q}&sort=relevance&page=1`));

  await page.getByRole('navigation', { name: '브랜드 카테고리' }).getByRole('link', { name: '하의' }).click();
  await expect(page).toHaveURL(/category=BOTTOM/);
  expect(await cardNames(page))
    .toEqual(await apiNames(page, `brandId=${brandId}&category=BOTTOM&q=${q}&sort=relevance&page=1`));
});

test('찜하면 찜 수가 오르고 찜 목록과 찜 많은순에 나온다', async ({ page }) => {
  await signUpAndLogin(page);
  const latest: List = await (await page.request.get('/api/products?category=OUTER&sort=latest&page=1')).json();
  const target = latest.items[0];

  await page.goto(`/products/${target.id}`);
  const heart = page.getByRole('button', { name: '찜' });
  await expect(heart).toHaveAttribute('aria-pressed', 'false');
  await heart.click();
  await expect(heart).toHaveAttribute('aria-pressed', 'true');
  // 상세의 찜은 하트 아이콘 상자라 찜 수만 글자로 보인다
  await expect(heart).toHaveText((target.wishCount + 1).toLocaleString('ko-KR'));

  try {
    await page.goto('/mypage');
    await page.getByRole('link', { name: '찜 목록' }).click();
    await expect(page).toHaveURL(/\/mypage\/wishes/);
    const wishedCard = page.locator('.product-card', { hasText: target.name });
    await expect(wishedCard.getByRole('button', { name: '찜' })).toHaveAttribute('aria-pressed', 'true');

    await page.goto('/products?category=OUTER&sort=latest&page=1');
    await page.getByRole('navigation', { name: '정렬' }).getByRole('link', { name: '찜 많은순' }).click();
    await expect(page).toHaveURL(/sort=wish_desc/);
    const byWish: List = await (await page.request.get('/api/products?category=OUTER&sort=wish_desc&page=1')).json();
    expect(await cardNames(page)).toEqual(byWish.items.map((i) => i.name));
    const counts = byWish.items.map((i) => i.wishCount);
    expect(counts).toEqual([...counts].sort((a, b) => b - a));
    // 이 페이지의 마지막 상품보다 찜이 많으면 반드시 이 페이지에 있다
    if (counts[counts.length - 1] < target.wishCount + 1) {
      expect(byWish.items.map((i) => i.id)).toContain(target.id);
    }
  } finally {
    await page.request.delete(`/api/products/${target.id}/wish`);
  }
});

test('로그인하지 않고 하트를 누르면 로그인한 뒤 보던 화면으로 돌아온다', async ({ page }) => {
  const email = await signUp(page);
  const path = '/products?category=TOP&sort=latest&page=1';
  await page.goto(path);
  await page.locator('.product-card').first().getByRole('button', { name: '찜' }).click();
  await page.waitForURL(/\/login\?redirect=/);
  expect(new URL(page.url()).searchParams.get('redirect')).toBe(path);

  await fillLogin(page, email);
  await page.waitForURL((url) => url.pathname === '/products');
  expect(new URL(page.url()).search).toBe('?category=TOP&sort=latest&page=1');
});
