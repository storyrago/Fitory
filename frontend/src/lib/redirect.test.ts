import assert from 'node:assert/strict';
import { test } from 'node:test';
import { safeRedirect } from './redirect.ts';

test('사이트 내부 경로는 그대로 쓴다', () => {
  assert.equal(safeRedirect('/mypage'), '/mypage');
  assert.equal(safeRedirect('/products?category=TOP&page=2'), '/products?category=TOP&page=2');
});

test('외부 주소와 값이 없는 경우는 메인으로 보낸다', () => {
  assert.equal(safeRedirect('https://evil.example.com'), '/');
  assert.equal(safeRedirect('//evil.example.com'), '/');
  assert.equal(safeRedirect('/\\evil.example.com'), '/');
  assert.equal(safeRedirect('mypage'), '/');
  assert.equal(safeRedirect(undefined), '/');
  assert.equal(safeRedirect(''), '/');
});
