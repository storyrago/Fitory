import assert from 'node:assert/strict';
import { test } from 'node:test';
import { historySummary, priceChart, reasonView, seoulToday, type PricePoint } from './insight.ts';

test('사유마다 제목과 근거 문장을 만든다', () => {
  assert.deepEqual(reasonView({ kind: 'OFF_SEASON', productSeasons: ['SPRING', 'SUMMER'], currentSeason: 'WINTER' }), {
    title: '이 상품의 계절이 지났어요',
    detail: '봄·여름 상품이에요. 지금은 겨울이에요.',
  });
  assert.deepEqual(reasonView({
    kind: 'OVERSTOCK', stock: 240, sold30Days: 45, daysOfSupply: 160, compareDays: 79, compareSeason: 'WINTER',
  }), {
    title: '재고가 많이 남아 있어요',
    detail: '남은 재고 240벌, 최근 30일 판매 속도로 약 160일분이에요. 겨울이 끝날 때까지 79일 남았어요.',
  });
  assert.equal(reasonView({
    kind: 'OVERSTOCK', stock: 120, sold30Days: 0, daysOfSupply: null, compareDays: 90, compareSeason: null,
  }).detail, '남은 재고 120벌, 최근 30일 동안 판매 기록이 없어요.');
  assert.deepEqual(reasonView({ kind: 'BROKEN_SIZES', soldOut: ['M', 'L'], available: ['S', 'XL'] }), {
    title: '일부 사이즈가 품절이에요',
    detail: 'M, L 사이즈가 품절이에요. S, XL 사이즈는 남아 있어요.',
  });
  assert.deepEqual(reasonView({ kind: 'LONG_DISCOUNT', windowDays: 90, fullPriceDays: 12 }), {
    title: '오랫동안 할인 중이에요',
    detail: '최근 90일 중 정가로 판 날이 12일이에요.',
  });
  assert.equal(reasonView({ kind: 'LONG_DISCOUNT', windowDays: 90, fullPriceDays: 0 }).detail,
    '최근 90일 동안 정가로 판 날이 없어요.');
});

test('문구에 금지 표현이 없다', () => {
  const banned = ['가짜', '위법', '부풀', '공정위', '법적', '털기', '떨이', '때문에', '마지막 기회'];
  const details = [
    reasonView({ kind: 'OFF_SEASON', productSeasons: ['SUMMER'], currentSeason: 'WINTER' }),
    reasonView({ kind: 'OVERSTOCK', stock: 240, sold30Days: 45, daysOfSupply: 160, compareDays: 79, compareSeason: 'WINTER' }),
    reasonView({ kind: 'BROKEN_SIZES', soldOut: ['M'], available: ['S'] }),
    reasonView({ kind: 'LONG_DISCOUNT', windowDays: 90, fullPriceDays: 12 }),
  ].flatMap((v) => [v.title, v.detail]);
  for (const text of details) {
    for (const word of banned) {
      assert.ok(!text.includes(word), `${text}에 ${word}`);
    }
  }
});

const history: PricePoint[] = [
  { from: '2026-03-02', to: '2026-10-23', listPrice: 59000, discountRate: 0, salePrice: 59000 },
  { from: '2026-10-23', to: null, listPrice: 59000, discountRate: 30, salePrice: 41300 },
];

test('계단 모양 선을 그린다', () => {
  const chart = priceChart(history, '2026-12-12', { width: 300, height: 100, padding: 10 });
  assert.ok(chart);
  assert.equal(chart.minPrice, 41300);
  assert.equal(chart.maxPrice, 59000);
  assert.equal(chart.startDate, '2026-03-02');
  assert.equal(chart.endDate, '2026-12-12');
  // 2026-03-02 ~ 2026-12-12는 285일, 2026-10-23은 235일째: x = 10 + 235 / 285 × 280 = 240.9
  assert.equal(chart.path, 'M 10 10 H 240.9 V 90 H 290');
  assert.equal(chart.points.length, 2);
  assert.equal(priceChart([], '2026-12-12', { width: 300, height: 100, padding: 10 }), null);
});

test('가격이 한 번도 바뀌지 않았으면 가운데 수평선이다', () => {
  const chart = priceChart([{ ...history[0], to: null }], '2026-12-12', { width: 300, height: 100, padding: 10 });
  assert.equal(chart?.path, 'M 10 50 H 290');
});

test('그래프를 글로 요약한다', () => {
  assert.equal(historySummary(history), '2026.03.02 59,000원에서 시작해 지금 41,300원이에요. 가격이 1번 바뀌었어요.');
  assert.equal(historySummary([{ ...history[0], to: null }]), '2026.03.02부터 59,000원으로 바뀌지 않았어요.');
});

test('서울 날짜로 오늘을 정한다', () => {
  // UTC 15:30은 서울 다음 날 00:30이다
  assert.equal(seoulToday(new Date('2026-12-11T15:30:00Z')), '2026-12-12');
});
