import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  bestHref,
  objectParticle,
  PICKS_DESCRIPTION,
  picksGuide,
  ratingText,
  sectionTitle,
  type PickSection,
} from './ranking.ts';

function section(overrides: Partial<PickSection>): PickSection {
  return { subType: 'HOODIE', subTypeName: '후드', category: 'TOP', reason: 'VIEWED', items: [], ...overrides };
}

test('베스트 주소는 고른 조건만 담고 1페이지는 생략한다', () => {
  assert.equal(bestHref({}), '/best');
  assert.equal(bestHref({ category: 'OUTER' }), '/best?category=OUTER');
  assert.equal(bestHref({ category: 'OUTER', subType: 'COAT', page: 1 }), '/best?category=OUTER&subType=COAT');
  assert.equal(bestHref({ category: 'TOP', page: 3 }), '/best?category=TOP&page=3');
});

test('받침이 있으면 을, 없으면 를이다', () => {
  assert.equal(objectParticle('후드'), '를');
  assert.equal(objectParticle('자켓'), '을');
  assert.equal(objectParticle('맨투맨'), '을');
  assert.equal(objectParticle('반바지'), '를');
  assert.equal(objectParticle('ABC'), '를');
});

test('구역 제목은 자주 본 세부 유형이나 카테고리에서 많이 찾는 세부 유형이다', () => {
  assert.equal(sectionTitle(section({})), '후드를 자주 보셔서');
  assert.equal(sectionTitle(section({ subTypeName: '코트', category: 'OUTER' })), '코트를 자주 보셔서');
  assert.equal(sectionTitle(section({ subTypeName: '패딩', category: 'OUTER' })), '패딩을 자주 보셔서');
  assert.equal(sectionTitle(section({ reason: 'POPULAR_CATEGORY' })), '상의에서 많이 찾는 후드');
  assert.equal(
    sectionTitle(section({ subTypeName: '데님', category: 'BOTTOM', reason: 'POPULAR_CATEGORY' })),
    '하의에서 많이 찾는 데님',
  );
});

test('개인화되지 않았으면 로그인 여부에 맞는 안내를 보인다', () => {
  assert.equal(picksGuide(true, true), null);
  assert.equal(picksGuide(false, false), '로그인하고 상품을 둘러보면 취향에 맞춰 드려요');
  assert.equal(picksGuide(false, true), '상품을 둘러보면 취향에 맞춰 드려요');
  assert.equal(PICKS_DESCRIPTION, '많이 팔린 상품은 빼고, 평이 좋은 상품과 새 상품을 골랐어요.');
});

test('별점은 후기가 있을 때만 소수 첫째 자리까지 보인다', () => {
  assert.equal(ratingText(4.3, 27), '★ 4.3 (27)');
  assert.equal(ratingText(5, 1), '★ 5.0 (1)');
  assert.equal(ratingText(null, 0), null);
});
