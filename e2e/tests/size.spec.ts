import { expect, test, type Page } from '@playwright/test';

const PASSWORD = 'Test1234!';
// member 시드의 시연 회원 중 "여러 벌 구매" 회원 (README 시연 계정 표)
const MULTI_EMAIL = 'demo-multi@fitory.com';
// "평소 사이즈만" 시연 회원. 상의 평소 사이즈 L이 있고 아우터를 산 적이 없다
const USUAL_EMAIL = 'demo-usual@fitory.com';
const CROSS_NOTE = '상의 기록 위주로 추정했어요. 아우터 종류에 따라 실제와 다를 수 있어요';
const LADDER_STATUSES = ['RECOMMENDED', 'CLOSE', 'TOO_SMALL', 'TOO_LARGE'];
const FIT_BOTTOM: Record<string, string> = { SLIM: '슬림', REGULAR: '레귤러', SEMI_OVER: '세미와이드', OVER: '와이드' };
const SILHOUETTE: Record<string, string> = {
  STRAIGHT: '스트레이트',
  TAPERED: '테이퍼드',
  BOOTCUT: '부츠컷',
  BALLOON: '벌룬',
  JOGGER: '조거',
};

type Garment = {
  id: number;
  brandName: string;
  productName: string;
  sizeLabel: string;
  included: boolean;
  remainingQuantity: number;
  fitFeedback: string | null;
};
type Recommendation = {
  status: string;
  basis: { garmentCount: number } | null;
  ladder: { position: number; points: { garmentId: number | null; position: number }[] } | null;
};
type Target = { productId: number; garmentCount: number; dotCount: number; garmentId: number };

async function login(page: Page, email: string) {
  await page.goto('/login');
  await page.getByLabel('이메일').fill(email);
  await page.getByLabel('비밀번호').fill(PASSWORD);
  await page.getByRole('button', { name: '로그인' }).click();
  await expect(page.getByRole('link', { name: '마이페이지' })).toBeVisible();
}

async function signUpByApiAndLogin(page: Page, prefix: string) {
  const email = `e2e-${prefix}-${Date.now()}@fitory.com`;
  const signUp = await page.request.post('/api/members', {
    data: { email, password: PASSWORD, name: '이투이', phone: '01011112222', termsAgreed: true },
  });
  expect(signUp.status()).toBe(201);
  await login(page, email);
}

async function firstProductId(page: Page, category: string): Promise<number> {
  const list = await (await page.request.get(`/api/products?category=${category}&sort=latest&page=1`)).json();
  return list.items[0].id;
}

function card(page: Page) {
  return page.getByRole('region', { name: '사이즈 추천' });
}

function usable(g: Garment): boolean {
  return g.included && g.remainingQuantity > 0;
}

/** 이전 실행이 중간에 실패해 빠진 채 남은 기준 옷을 다시 넣는다. */
async function includeAll(page: Page) {
  for (const category of ['TOP', 'OUTER', 'BOTTOM']) {
    const garments: Garment[] = await (await page.request.get(`/api/sizes/garments?category=${category}`)).json();
    for (const g of garments.filter((x) => !x.included && x.remainingQuantity > 0)) {
      await page.request.patch(`/api/sizes/garments/${g.id}`, { data: { included: true } });
    }
  }
}

/** 기준 옷 2벌 이상으로 사다리가 나오는 상품과, 그 사다리에 점으로 찍힌 옷 하나를 찾는다. */
async function findTarget(page: Page): Promise<Target | null> {
  for (const category of ['TOP', 'BOTTOM', 'OUTER']) {
    const garments: Garment[] = await (await page.request.get(`/api/sizes/garments?category=${category}`)).json();
    if (garments.filter(usable).length < 2) {
      continue;
    }
    const list = await (await page.request.get(`/api/products?category=${category}&sort=latest&page=1`)).json();
    for (const product of list.items as { id: number }[]) {
      const rec: Recommendation = await (
        await page.request.get(`/api/sizes/recommendations?productId=${product.id}`)
      ).json();
      if (!LADDER_STATUSES.includes(rec.status) || !rec.basis || rec.basis.garmentCount < 2 || !rec.ladder) {
        continue;
      }
      const point = rec.ladder.points.find((p) => p.garmentId !== null);
      if (point && point.garmentId !== null) {
        return {
          productId: product.id,
          garmentCount: rec.basis.garmentCount,
          dotCount: rec.ladder.points.length,
          garmentId: point.garmentId,
        };
      }
    }
  }
  return null;
}

/** 시드 주문의 이벤트가 size에서 처리될 때까지 기다린다. */
async function waitForTarget(page: Page): Promise<Target> {
  for (let i = 0; i < 30; i++) {
    const target = await findTarget(page);
    if (target) {
      return target;
    }
    await page.waitForTimeout(2_000);
  }
  throw new Error('기준 옷 2벌 이상으로 추천되는 상품을 찾지 못했습니다');
}

test('가입하고 평소 사이즈를 넣으면 상품 상세에 평소 사이즈 기준 추천이 나온다', async ({ page }) => {
  const email = `e2e-size-${Date.now()}@fitory.com`;
  await page.goto('/signup');
  await page.getByLabel('이메일').fill(email);
  await page.getByLabel('비밀번호', { exact: true }).fill(PASSWORD);
  await page.getByLabel('비밀번호 확인').fill(PASSWORD);
  await page.getByLabel('이름').fill('이투이');
  await page.getByLabel('휴대폰 번호').fill('01011112222');
  await page.getByLabel('약관에 동의합니다').check();
  await page.getByRole('button', { name: '가입하기' }).click();

  await expect(page).toHaveURL(/\/onboarding\/size\?next=%2F$/);
  // 문자 표기는 M·L·XL만 있다.
  await expect(page.getByLabel('상의 사이즈').locator('option[value="KR_TOP_LETTER:S"]')).toHaveCount(0);
  await expect(page.getByLabel('상의 사이즈').locator('option[value="KR_TOP_LETTER:XXL"]')).toHaveCount(0);
  await expect(page.getByLabel('바지 사이즈').locator('option[value="KR_BOTTOM_LETTER:S"]')).toHaveCount(0);
  await expect(page.getByText('S나 XXL을 입는다면 상의는 숫자(90, 110), 바지는 허리 인치로 고릅니다.')).toBeVisible();
  await page.getByLabel('상의 사이즈').selectOption('KR_TOP_LETTER:L');
  await page.getByLabel('바지 사이즈').selectOption('KR_BOTTOM_INCH:32');
  await page.getByRole('button', { name: '저장' }).click();
  await expect(page).toHaveURL('http://localhost:8080/');

  await page.goto(`/products/${await firstProductId(page, 'TOP')}`);
  await expect(card(page)).toContainText('님의 평소 사이즈로 추정했어요');
  await expect(card(page)).toContainText('평소 사이즈로는 비교하지 못한 항목: 총장');
  await expect(card(page).locator('.ladder-dot[data-usual="true"]')).toHaveCount(1);

  await page.goto('/mypage');
  await page.getByRole('link', { name: '사이즈 관리' }).click();
  await expect(page.getByLabel('상의 사이즈')).toHaveValue('KR_TOP_LETTER:L');
  await expect(page.getByLabel('바지 사이즈')).toHaveValue('KR_BOTTOM_INCH:32');
  await page.getByLabel('상의 사이즈').selectOption('KR_TOP_LETTER:XL');
  await page.getByRole('button', { name: '저장' }).click();
  await expect(page.getByText('평소 사이즈를 저장했습니다.')).toBeVisible();
});

test('평소 사이즈가 없으면 카드의 링크로 입력하고 그 상품으로 돌아온다', async ({ page }) => {
  await signUpByApiAndLogin(page, 'size-later');
  const productId = await firstProductId(page, 'TOP');
  await page.goto(`/products/${productId}`);
  await expect(card(page)).toContainText('평소 사이즈를 입력하면 추천합니다');

  await card(page).getByRole('link', { name: '평소 사이즈 입력하기' }).click();
  await expect(page).toHaveURL(new RegExp(`/onboarding/size\\?next=%2Fproducts%2F${productId}$`));
  await page.getByLabel('상의 사이즈').selectOption('KR_TOP_NUMBER:100');
  await page.getByRole('button', { name: '저장' }).click();

  await expect(page).toHaveURL(new RegExp(`/products/${productId}$`));
  await expect(card(page)).toContainText('님의 평소 사이즈로 추정했어요');
});

test('비로그인이면 로그인 안내, 추천을 못 받으면 카드만 안내하고 상품 화면은 뜬다', async ({ page }) => {
  const productId = await firstProductId(page, 'TOP');
  const detail = await (await page.request.get(`/api/products/${productId}`)).json();
  await page.goto(`/products/${productId}`);
  await expect(card(page).getByRole('link', { name: '로그인하면 추천' })).toBeVisible();

  await page.route('**/api/sizes/recommendations**', (route) => route.fulfill({ status: 502, body: 'Bad Gateway' }));
  await page.reload();
  await expect(card(page)).toContainText('추천을 불러오지 못했습니다');
  await expect(page.getByRole('heading', { level: 1, name: detail.name })).toBeVisible();
  await expect(page.getByRole('table', { name: '사이즈별 실측표' })).toBeVisible();
});

test('바지 상세는 핏과 실루엣을 함께 보여 준다', async ({ page }) => {
  const productId = await firstProductId(page, 'BOTTOM');
  const detail = await (await page.request.get(`/api/products/${productId}`)).json();
  // 합친 이름은 product가 fitName에 채워 준다(PR1). 화면은 그대로 보여 준다
  expect(detail.fitName).toBe(`${FIT_BOTTOM[detail.fit]} · ${SILHOUETTE[detail.silhouette]}`);
  await page.goto(`/products/${productId}`);
  await expect(page.getByText(`핏: ${detail.fitName}`)).toBeVisible();
});

test('여러 벌 구매 회원이 [바꾸기]에서 한 벌을 빼면 추천이 다시 계산된다', async ({ page }) => {
  test.setTimeout(120_000);
  await login(page, MULTI_EMAIL);
  await includeAll(page);
  const target = await waitForTarget(page);

  try {
    await page.goto(`/products/${target.productId}`);
    const c = card(page);
    await expect(c).toContainText('님의 구매 기록을 분석했어요');
    await expect(c.locator('.ladder-dot')).toHaveCount(target.dotCount);

    await c.getByRole('button', { name: '바꾸기' }).click();
    await expect(c).toContainText('작은 쪽');
    await expect(c).toContainText('가장 가까운 옷');
    const checkbox = c.locator(`#garment-${target.garmentId}`);
    await expect(checkbox).toBeChecked();
    // 서버가 저장한 뒤에야 체크 상태가 바뀌므로 uncheck() 대신 click()을 쓴다
    await checkbox.click();
    await expect(checkbox).not.toBeChecked();

    await expect(c).not.toContainText('벌 기준');
    await expect(c.locator('.ladder-dot')).toHaveCount(target.dotCount - 1);
    const after: Recommendation = await (
      await page.request.get(`/api/sizes/recommendations?productId=${target.productId}`)
    ).json();
    expect(after.basis?.garmentCount).toBe(target.garmentCount - 1);
  } finally {
    await page.request.patch(`/api/sizes/garments/${target.garmentId}`, { data: { included: true } });
  }
});

test('아우터를 산 적 없는 회원도 상의 평소 사이즈로 아우터 추천과 주의 문구를 본다', async ({ page }) => {
  await login(page, USUAL_EMAIL);
  const me = await (await page.request.get('/api/members/me')).json();

  await page.goto(`/products/${await firstProductId(page, 'OUTER')}`);

  const c = card(page);
  await expect(c).toContainText(`${me.name}님의 평소 사이즈로 추정했어요`);
  await expect(c).toContainText(CROSS_NOTE);
  await expect(c).not.toContainText('아우터는 구매 기록이 생기면 추천');
  await expect(c.locator('.ladder-dot[data-usual="true"]')).toHaveCount(1);
});

/** 사다리에 점으로 찍혔고 전체 위치와 떨어져 있어, 잘 맞음을 누르면 전체 위치가 움직이는 상의 한 벌을 찾는다. */
async function findFeedbackTarget(page: Page): Promise<{ productId: number; garment: Garment; position: number } | null> {
  const garments: Garment[] = await (await page.request.get('/api/sizes/garments?category=TOP')).json();
  const list = await (await page.request.get('/api/products?category=TOP&sort=latest&page=1')).json();
  for (const product of list.items as { id: number }[]) {
    const rec: Recommendation = await (
      await page.request.get(`/api/sizes/recommendations?productId=${product.id}`)
    ).json();
    if (!rec.ladder || rec.ladder.points.length < 2) continue;
    for (const point of rec.ladder.points) {
      const garment = garments.find((g) => g.id === point.garmentId);
      if (garment && Math.abs(point.position - rec.ladder.position) >= 0.1) {
        return { productId: product.id, garment, position: rec.ladder.position };
      }
    }
  }
  return null;
}

async function ladderPosition(page: Page, productId: number): Promise<number | undefined> {
  const rec: Recommendation = await (await page.request.get(`/api/sizes/recommendations?productId=${productId}`)).json();
  return rec.ladder?.position;
}

test('마이페이지에서 잘 맞음을 누르면 추천 위치가 바뀌고 다시 누르면 돌아온다', async ({ page }) => {
  test.setTimeout(120_000);
  await login(page, MULTI_EMAIL);
  await includeAll(page);
  // 이전 실행이 남긴 표시를 지운다
  const tops: Garment[] = await (await page.request.get('/api/sizes/garments?category=TOP')).json();
  for (const g of tops.filter((x) => x.fitFeedback !== null)) {
    await page.request.put(`/api/sizes/garments/${g.id}/fit-feedback`, { data: { fitFeedback: null } });
  }
  await expect.poll(() => findFeedbackTarget(page), { timeout: 60_000 }).not.toBeNull();
  const target = (await findFeedbackTarget(page))!;
  const g = target.garment;

  try {
    await page.goto('/mypage/size');
    const group = page.getByRole('group', { name: `${g.brandName} ${g.productName} (${g.sizeLabel}) 핏 표시` });
    const good = group.getByRole('button', { name: '잘 맞음' });

    await good.click();
    await expect(good).toHaveAttribute('aria-pressed', 'true');
    await expect.poll(() => ladderPosition(page, target.productId)).not.toBe(target.position);

    await good.click();
    await expect(good).toHaveAttribute('aria-pressed', 'false');
    await expect.poll(() => ladderPosition(page, target.productId)).toBe(target.position);
  } finally {
    await page.request.put(`/api/sizes/garments/${g.id}/fit-feedback`, { data: { fitFeedback: null } });
  }
});
