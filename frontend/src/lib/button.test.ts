import assert from 'node:assert/strict';
import { test } from 'node:test';
import { buttonClass } from './button.ts';

test('기본은 파랑 채움 버튼이다', () => {
  const c = buttonClass();
  assert.match(c, /bg-brand/);
  assert.match(c, /text-white/);
  assert.match(c, /h-\[52px\]/);
});

test('테두리 버튼은 흰 바탕에 파랑 테두리다', () => {
  const c = buttonClass('outline');
  assert.match(c, /border-brand/);
  assert.match(c, /bg-white/);
  assert.doesNotMatch(c, /bg-brand/);
});

test('덧붙인 클래스를 끝에 붙인다', () => {
  assert.ok(buttonClass('primary', 'w-full').endsWith(' w-full'));
});
