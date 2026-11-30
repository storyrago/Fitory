import { expect, test, type APIRequestContext, type Page } from '@playwright/test';

async function apiNames(request: APIRequestContext, query: string): Promise<string[]> {
  const res = await request.get(`/api/products?${query}`);
  const body = await res.json();
  return body.items.map((item: { name: string }) => item.name);
}

async function cardNames(page: Page): Promise<string[]> {
  return page.locator('.product-card .name').allTextContents();
}

test('카테고리, 세부 유형, 정렬, 페이지를 바꾸면 주소와 내용이 함께 바뀐다', async ({ page, request }) => {
  await page.goto('/');
  await page.getByRole('navigation', { name: '카테고리' }).getByRole('link', { name: '아우터' }).click();
  await expect(page).toHaveURL(/category=OUTER&sort=latest&page=1$/);
  await expect(page.getByRole('heading', { level: 1, name: '아우터' })).toBeVisible();
  await expect(page.locator('.product-card')).toHaveCount(20);
  expect(await cardNames(page)).toEqual(await apiNames(request, 'category=OUTER&sort=latest&page=1'));

  await page.getByRole('navigation', { name: '세부 유형' }).getByRole('link', { name: '코트' }).click();
  await expect(page).toHaveURL(/category=OUTER&subType=COAT&sort=latest&page=1$/);
  expect(await cardNames(page)).toEqual(await apiNames(request, 'category=OUTER&subType=COAT&sort=latest&page=1'));

  await page.getByRole('navigation', { name: '정렬' }).getByRole('link', { name: '낮은 가격순' }).click();
  await expect(page).toHaveURL(/category=OUTER&subType=COAT&sort=price_asc&page=1$/);
  expect(await cardNames(page)).toEqual(await apiNames(request, 'category=OUTER&subType=COAT&sort=price_asc&page=1'));

  await page.getByRole('navigation', { name: '세부 유형' }).getByRole('link', { name: '전체' }).click();
  await expect(page).toHaveURL(/category=OUTER&sort=price_asc&page=1$/);

  await page.getByRole('navigation', { name: '페이지' }).getByRole('link', { name: '2', exact: true }).click();
  await expect(page).toHaveURL(/category=OUTER&sort=price_asc&page=2$/);
  expect(await cardNames(page)).toEqual(await apiNames(request, 'category=OUTER&sort=price_asc&page=2'));
});

test('범위를 벗어난 페이지와 숫자가 아닌 페이지는 1페이지로 보낸다', async ({ page }) => {
  await page.goto('/products?category=OUTER&page=999');
  await expect(page).toHaveURL(/category=OUTER&sort=latest&page=1$/);
  await page.goto('/products?category=OUTER&page=abc');
  await expect(page).toHaveURL(/category=OUTER&sort=latest&page=1$/);
});

test('없는 카테고리는 찾을 수 없습니다 화면이다', async ({ page }) => {
  await page.goto('/products?category=SHOES');
  await expect(page.getByRole('heading', { name: '찾을 수 없습니다' })).toBeVisible();
});

test('전 사이즈 품절 상품에는 품절 표시가 붙는다', async ({ page, request }) => {
  // 시드 규칙: 번호가 25의 배수인 상품은 전 사이즈 품절이다. 그 상품이 있는 페이지를 API로 찾는다
  const first = await (await request.get('/api/products?category=TOP')).json();
  let found: { name: string; page: number } | null = null;
  for (let p = 1; p <= first.totalPages && !found; p++) {
    const body = await (await request.get(`/api/products?category=TOP&page=${p}`)).json();
    const item = body.items.find((i: { soldOut: boolean }) => i.soldOut);
    if (item) {
      found = { name: item.name, page: p };
    }
  }
  expect(found).not.toBeNull();
  await page.goto(`/products?category=TOP&sort=latest&page=${found!.page}`);
  await expect(page.locator('.product-card', { hasText: found!.name }).locator('.badge')).toHaveText('품절');
});
