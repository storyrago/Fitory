import { expect, test } from '@playwright/test';

test('상품 상세에 가격과 사이즈표와 사이즈별 재고가 보인다', async ({ page, request }) => {
  const api = await (await request.get('/api/products/1')).json();
  await page.goto('/products/1');

  await expect(page.getByRole('heading', { level: 1, name: api.name })).toBeVisible();
  await expect(page.getByText(api.brand.name).first()).toBeVisible();
  await expect(page.getByText(`${api.salePrice.toLocaleString('ko-KR')}원`).first()).toBeVisible();
  await expect(page.getByText(`핏: ${api.fitName}`)).toBeVisible();

  const table = page.getByRole('table', { name: '사이즈별 실측표' });
  await expect(table.getByRole('columnheader')).toHaveText(['사이즈', '총장', '어깨너비', '가슴단면', '소매길이']);
  await expect(table.locator('tbody tr')).toHaveCount(api.sizeChart.sizes.length);
  const firstSize = api.sizeChart.sizes[0];
  await expect(table.locator('tbody tr').first()).toContainText(firstSize.label);
  await expect(table.locator('tbody tr').first()).toContainText(firstSize.values.TOTAL_LENGTH.toFixed(1));

  await expect(page.getByRole('list', { name: '사이즈별 재고' }).getByRole('listitem'))
    .toHaveCount(api.stocks.length);
});

test('베스트의 사이즈표에는 소매길이가 없다', async ({ page, request }) => {
  const list = await (await request.get('/api/products?category=OUTER&subType=VEST')).json();
  await page.goto(`/products/${list.items[0].id}`);
  const table = page.getByRole('table', { name: '사이즈별 실측표' });
  await expect(table.getByRole('columnheader')).toHaveText(['사이즈', '총장', '어깨너비', '가슴단면']);
});

test('전 사이즈 품절 상품은 모든 사이즈가 품절로 보인다', async ({ page }) => {
  await page.goto('/products/25');
  const items = page.getByRole('list', { name: '사이즈별 재고' }).getByRole('listitem');
  const count = await items.count();
  expect(count).toBeGreaterThan(0);
  for (let i = 0; i < count; i++) {
    await expect(items.nth(i)).toContainText('품절');
  }
});

test('판매 중지 상품에는 안내가 보인다', async ({ page }) => {
  await page.goto('/products/40');
  await expect(page.getByText('현재 판매하지 않는 상품입니다')).toBeVisible();
  await page.goto('/products/1');
  await expect(page.getByText('현재 판매하지 않는 상품입니다')).toHaveCount(0);
});

test('없는 상품은 찾을 수 없습니다 화면이다', async ({ page }) => {
  await page.goto('/products/99999999');
  await expect(page.getByRole('heading', { name: '찾을 수 없습니다' })).toBeVisible();
  await page.goto('/products/abc');
  await expect(page.getByRole('heading', { name: '찾을 수 없습니다' })).toBeVisible();
});

test('상품 상세에 판매사의 소재 정보가 보인다', async ({ page, request }) => {
  const api = await (await request.get('/api/products/1')).json();
  expect(api.materials.length).toBeGreaterThan(0);
  await page.goto('/products/1');

  const region = page.getByRole('region', { name: '소재 정보' });
  await expect(region.getByText('소재', { exact: true })).toBeVisible();
  await expect(region).toContainText(`${api.materials[0].percent}%`);
  await expect(region.getByText('계절', { exact: true })).toBeVisible();
});
