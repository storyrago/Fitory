import { expect, test, type APIRequestContext } from '@playwright/test';

/** 가격 변경은 내부 API라 nginx를 거치지 않고 이 컴퓨터에 열어 둔 product 주소로 부른다. */
const PRODUCT_DIRECT = 'http://localhost:8082';

type Insight = {
  evaluated: boolean;
  reasons: { kind: string }[];
  priceHistory: { discountRate: number; salePrice: number; to: string | null }[];
};

const TITLES: Record<string, string> = {
  OFF_SEASON: '이 상품의 계절이 지났어요',
  OVERSTOCK: '재고가 많이 남아 있어요',
  BROKEN_SIZES: '일부 사이즈가 품절이에요',
  LONG_DISCOUNT: '오랫동안 할인 중이에요',
};

/** 할인율 높은 순으로 훑어 사유가 하나 이상 붙은 첫 상품을 찾는다. 시드 상품 번호에 기대지 않는다. */
async function productWithReason(request: APIRequestContext): Promise<{ id: number; insight: Insight }> {
  for (const category of ['TOP', 'OUTER', 'BOTTOM']) {
    for (let page = 1; page <= 2; page++) {
      const list = await (await request.get(`/api/products?category=${category}&sort=discount_desc&page=${page}`)).json();
      for (const item of list.items) {
        const insight: Insight = await (await request.get(`/api/products/${item.id}/price-insight`)).json();
        if (insight.evaluated && insight.reasons.length > 0) {
          return { id: item.id, insight };
        }
      }
    }
  }
  throw new Error('할인 사유가 붙은 상품을 찾지 못했습니다. 3-B 시드가 돌았는지 확인하세요');
}

test('할인 중인 상품에 할인 사유와 안내와 가격 이력 그래프가 상세 설명과 후기 사이에 보인다', async ({ page, request }) => {
  const { id, insight } = await productWithReason(request);
  await page.goto(`/products/${id}`);

  const analysis = page.getByRole('region', { name: 'Fitory 분석' });
  await expect(analysis.getByRole('heading', { name: '할인 사유로 보이는 점' })).toBeVisible();
  for (const reason of insight.reasons) {
    await expect(analysis.getByText(TITLES[reason.kind])).toBeVisible();
  }
  await expect(analysis.getByText('판매자가 밝힌 할인 이유와 다를 수 있어요', { exact: false })).toBeVisible();
  await expect(analysis.getByRole('img')).toBeVisible();

  const analysisTop = (await analysis.boundingBox())!.y;
  const descriptionTop = (await page.getByRole('heading', { name: '상세 설명' }).boundingBox())!.y;
  const reviewsTop = (await page.getByRole('region', { name: '후기' }).boundingBox())!.y;
  expect(analysisTop).toBeGreaterThan(descriptionTop);
  expect(analysisTop).toBeLessThan(reviewsTop);
});

test('가격을 바꾸면 가격과 이력에 바로 반영되고 할인이 없으면 사유 영역이 없다', async ({ page, request }) => {
  const id = 2;
  const before = await (await request.get(`/api/products/${id}`)).json();
  try {
    const changed = await request.put(`${PRODUCT_DIRECT}/internal/products/${id}/price`, {
      data: { listPrice: before.listPrice, discountRate: 0 },
    });
    expect(changed.ok()).toBeTruthy();

    await page.goto(`/products/${id}`);
    await expect(page.locator('.sale')).toContainText(`${before.listPrice.toLocaleString('ko-KR')}원`);
    const analysis = page.getByRole('region', { name: 'Fitory 분석' });
    await expect(analysis.getByRole('img')).toBeVisible();
    await expect(analysis.getByRole('heading', { name: '할인 사유로 보이는 점' })).toHaveCount(0);

    const insight: Insight = await (await request.get(`/api/products/${id}/price-insight`)).json();
    const last = insight.priceHistory[insight.priceHistory.length - 1];
    expect(last.discountRate).toBe(0);
    expect(last.to).toBeNull();
  } finally {
    // 같은 날 되돌리면 하루 안의 구간이라 그래프에는 남지 않는다
    await request.put(`${PRODUCT_DIRECT}/internal/products/${id}/price`, {
      data: { listPrice: before.listPrice, discountRate: before.discountRate },
    });
  }
});

test('후기가 있는 상품은 후기 목록 위에 별점 평균과 개수가 보인다', async ({ page, request }) => {
  const list = await (await request.get('/api/products?category=TOP&sort=latest&page=1')).json();
  let found: { id: number; summary: { count: number; averageRating: number } } | undefined;
  for (const item of list.items) {
    const summary = await (await request.get(`/api/reviews/summary?productId=${item.id}`)).json();
    if (summary.count > 0) {
      found = { id: item.id, summary };
      break;
    }
  }
  test.skip(!found, '후기가 있는 상품이 없습니다. scripts/e2e-review.sh를 먼저 실행하면 후기가 생깁니다');

  await page.goto(`/products/${found!.id}`);
  await expect(page.getByRole('region', { name: '후기' })
    .getByText(`★ ${found!.summary.averageRating.toFixed(1)} (${found!.summary.count}개)`)).toBeVisible();
});
