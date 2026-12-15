import assert from 'node:assert/strict';
import { test } from 'node:test';
import { brandHref, defaultSort, pageParam, pageWindow, productListHref, SEARCH_SORTS, searchHref } from './query.ts';

test('조건을 모두 주소에 담는다', () => {
  assert.equal(
    productListHref({ category: 'TOP', subType: 'SHIRT', sort: 'price_asc', page: 3 }),
    '/products?category=TOP&subType=SHIRT&sort=price_asc&page=3',
  );
});

test('정렬과 페이지를 생략하면 최신순 1페이지다', () => {
  assert.equal(productListHref({ category: 'OUTER' }), '/products?category=OUTER&sort=latest&page=1');
});

test('페이지 번호는 현재 페이지 주변 다섯 개를 보여 준다', () => {
  assert.deepEqual(pageWindow(1, 13), [1, 2, 3, 4, 5]);
  assert.deepEqual(pageWindow(7, 13), [5, 6, 7, 8, 9]);
  assert.deepEqual(pageWindow(13, 13), [9, 10, 11, 12, 13]);
  assert.deepEqual(pageWindow(1, 2), [1, 2]);
  assert.deepEqual(pageWindow(1, 0), []);
});

test('검색 주소는 검색어를 담고 기본 정렬과 1페이지는 생략한다', () => {
  assert.equal(searchHref({ q: '린넨 셔츠' }), '/search?q=%EB%A6%B0%EB%84%A8+%EC%85%94%EC%B8%A0');
  assert.equal(searchHref({ q: '셔츠', category: 'TOP', sort: 'price_asc', page: 2 }),
    '/search?q=%EC%85%94%EC%B8%A0&category=TOP&sort=price_asc&page=2');
  assert.equal(searchHref({ q: '셔츠', sort: 'relevance', page: 1 }), '/search?q=%EC%85%94%EC%B8%A0');
});

test('브랜드 주소의 기본 정렬은 검색어가 있으면 관련도순, 없으면 최신순이다', () => {
  assert.equal(brandHref(7, {}), '/brands/7');
  assert.equal(brandHref(7, { sort: 'latest' }), '/brands/7');
  assert.equal(brandHref(7, { category: 'BOTTOM', sort: 'wish_desc', page: 3 }),
    '/brands/7?category=BOTTOM&sort=wish_desc&page=3');
  assert.equal(brandHref(7, { q: '셔츠', sort: 'relevance' }), '/brands/7?q=%EC%85%94%EC%B8%A0');
  assert.equal(brandHref(7, { q: '셔츠', sort: 'latest' }), '/brands/7?q=%EC%85%94%EC%B8%A0&sort=latest');
  assert.equal(defaultSort(undefined), 'latest');
  assert.equal(defaultSort('셔츠'), 'relevance');
});

test('검색 결과의 정렬은 관련도순이 맨 앞이고 목록 정렬을 모두 갖는다', () => {
  assert.deepEqual(SEARCH_SORTS.map((s) => s.code), [
    'relevance', 'latest', 'price_asc', 'price_desc', 'discount_desc', 'sales_desc', 'rating_desc', 'wish_desc',
  ]);
  assert.equal(SEARCH_SORTS.find((s) => s.code === 'rating_desc')?.name, '별점순');
  assert.equal(SEARCH_SORTS.find((s) => s.code === 'wish_desc')?.name, '찜 많은순');
});

test('페이지 값이 숫자가 아니거나 1보다 작으면 1페이지다', () => {
  assert.equal(pageParam(undefined), 1);
  assert.equal(pageParam('3'), 3);
  assert.equal(pageParam('0'), 1);
  assert.equal(pageParam('abc'), 1);
  assert.equal(pageParam('1234567890'), 1);
});
