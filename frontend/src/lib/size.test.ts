import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  basisText,
  decodeChoice,
  differenceText,
  encodeChoice,
  fitLabel,
  groupLabel,
  headline,
  highlightedSizes,
  ladderDots,
  ladderTicks,
  ladderX,
  noDataText,
  optionText,
  preferredSize,
  profileBody,
  showsChangeButton,
  summaryText,
  thighNotes,
  type Recommendation,
} from './size.ts';

function rec(overrides: Partial<Recommendation>): Recommendation {
  return {
    status: 'RECOMMENDED',
    category: 'TOP',
    sizes: ['L'],
    preference: null,
    basis: { garmentCount: 3, usesUsualSize: false },
    ladder: null,
    summary: null,
    differences: [],
    missingItems: [],
    noDataReason: null,
    ...overrides,
  };
}

test('U1 기준 옷 목록의 핏 이름은 바지만 세미와이드·와이드로 바꾼다', () => {
  assert.equal(fitLabel('BOTTOM', 'SEMI_OVER'), '세미와이드');
  assert.equal(fitLabel('BOTTOM', 'OVER'), '와이드');
  assert.equal(fitLabel('TOP', 'SEMI_OVER'), '세미오버');
  assert.equal(fitLabel('BOTTOM', 'REGULAR'), '레귤러');
  assert.equal(fitLabel('TOP', 'UNKNOWN'), 'UNKNOWN');
});

test('U2 사이즈 선택값을 표기 체계와 라벨로 나누고 저장 본문을 만든다', () => {
  assert.equal(encodeChoice('KR_TOP_LETTER', 'L'), 'KR_TOP_LETTER:L');
  assert.equal(encodeChoice(null, null), '');
  assert.deepEqual(decodeChoice('KR_BOTTOM_INCH:32'), { system: 'KR_BOTTOM_INCH', label: '32' });
  assert.equal(decodeChoice(''), null);
  assert.deepEqual(profileBody('KR_TOP_NUMBER:100', '', ''), {
    topSystem: 'KR_TOP_NUMBER',
    topLabel: '100',
    bottomSystem: null,
    bottomLabel: null,
    usualFit: null,
  });
  assert.deepEqual(profileBody('', 'KR_BOTTOM_LETTER:M', 'SEMI_OVER'), {
    topSystem: null,
    topLabel: null,
    bottomSystem: 'KR_BOTTOM_LETTER',
    bottomLabel: 'M',
    usualFit: 'SEMI_OVER',
  });
});

test('U3 판정별 첫 줄과 강조할 사이즈', () => {
  assert.equal(headline(rec({})), '추천 L');
  assert.deepEqual(highlightedSizes(rec({})), ['L']);

  const close = rec({ status: 'CLOSE', sizes: ['M', 'L'] });
  assert.equal(headline(close), 'M 또는 L');
  assert.equal(preferredSize(close), null);
  assert.deepEqual(highlightedSizes(close), ['M', 'L']);

  const snug = rec({ status: 'CLOSE', sizes: ['M', 'L'], preference: 'SNUG' });
  assert.equal(preferredSize(snug), 'M');
  assert.equal(headline(snug), '추천 M (M 또는 L)');
  assert.deepEqual(highlightedSizes(snug), ['M']);

  const roomy = rec({ status: 'CLOSE', sizes: ['M', 'L'], preference: 'ROOMY' });
  assert.equal(preferredSize(roomy), 'L');
  assert.equal(headline(roomy), '추천 L (M 또는 L)');

  assert.equal(headline(rec({ status: 'TOO_SMALL', sizes: [] })), '가장 큰 사이즈도 작음');
  assert.equal(headline(rec({ status: 'TOO_LARGE', sizes: [] })), '가장 작은 사이즈도 큼');
  assert.deepEqual(highlightedSizes(rec({ status: 'TOO_SMALL', sizes: [] })), []);
  assert.equal(headline(rec({ status: 'SINGLE_SIZE', sizes: [] })), '사이즈가 하나인 상품');
  assert.equal(headline(rec({ status: 'NO_DATA', sizes: [] })), '');
});

test('U4 근거 문구: 구매한 옷 수, 평소 사이즈만 쓸 때의 안내', () => {
  assert.equal(basisText(rec({}), 'TOP'), '구매한 옷 3벌 기준');
  assert.equal(basisText(rec({ basis: { garmentCount: 2, usesUsualSize: true } }), 'TOP'), '구매한 옷 2벌과 평소 사이즈 기준');
  const usualOnly = rec({ basis: { garmentCount: 0, usesUsualSize: true } });
  assert.equal(basisText(usualOnly, 'TOP'), '평소 사이즈 기준 · 길이는 구매 기록이 생기면 반영');
  assert.equal(basisText(usualOnly, 'BOTTOM'), '평소 사이즈 기준 · 허벅지·길이는 구매 기록이 생기면 반영');
  assert.equal(basisText(rec({ basis: { garmentCount: 0, usesUsualSize: false } }), 'TOP'), '');
  assert.equal(basisText(rec({ basis: null }), 'TOP'), '');
});

test('U5 cm 차이는 부호와 0.5 단위로 보여 준다', () => {
  assert.equal(differenceText({ item: 'CHEST', cm: 2 }), '가슴 약 +2cm');
  assert.equal(differenceText({ item: 'THIGH', cm: 2.5 }), '허벅지 약 +2.5cm');
  assert.equal(differenceText({ item: 'TOTAL_LENGTH', cm: -1.5 }), '총장 약 -1.5cm');
  assert.equal(differenceText({ item: 'WAIST', cm: 0 }), '허리 차이 없음');
});

test('U6 [바꾸기] 요약, 추천하지 않는 이유, [바꾸기] 버튼 노출', () => {
  assert.equal(summaryText({ smallerCount: 1, largerCount: 2, closestGarmentName: 'A' }), '작은 쪽 1벌 / 큰 쪽 2벌');
  assert.equal(noDataText('NO_PROFILE'), '평소 사이즈를 입력하면 추천합니다');
  assert.equal(noDataText('OUTER_NEEDS_PURCHASE'), '아우터는 구매 기록이 생기면 추천');
  assert.equal(noDataText('NO_COMPARABLE_ITEMS'), '비교할 수 있는 실측이 없어 추천하지 않습니다');
  assert.equal(noDataText(null), '비교할 수 있는 실측이 없어 추천하지 않습니다');

  assert.equal(showsChangeButton(rec({})), true);
  assert.equal(showsChangeButton(rec({ status: 'SINGLE_SIZE' })), true);
  assert.equal(showsChangeButton(rec({ status: 'NO_DATA', noDataReason: 'OUTER_NEEDS_PURCHASE' })), true);
  assert.equal(showsChangeButton(rec({ status: 'NO_DATA', noDataReason: 'NO_PROFILE' })), false);
  assert.equal(showsChangeButton(rec({ status: 'LOGIN_REQUIRED' })), false);
});

test('U7 사다리: 눈금 위치, 끝 밖 자르기, 겹치는 점은 윗줄로 올린다 (설계서 6.6 예시)', () => {
  assert.deepEqual(ladderTicks(['S', 'M', 'L', 'XL']), [
    { label: 'S', x: 58 },
    { label: 'M', x: 126 },
    { label: 'L', x: 194 },
    { label: 'XL', x: 262 },
  ]);
  assert.equal(ladderX(2.04, 4), 196.72);
  assert.equal(ladderX(-3, 4), 24);
  assert.equal(ladderX(10, 4), 296);

  const dots = ladderDots({
    sizeLabels: ['S', 'M', 'L', 'XL'],
    position: 2.04,
    points: [
      { garmentId: 5, name: '맨투맨', usualSize: false, position: 1.55 },
      { garmentId: 6, name: '반팔티 레귤러', usualSize: false, position: 2.23 },
      { garmentId: 7, name: '반팔티 오버', usualSize: false, position: 2.15 },
      { garmentId: null, name: '평소 사이즈 L', usualSize: true, position: 2.1 },
    ],
  });
  assert.deepEqual(dots, [
    { key: 'g5', x: 163.4, row: 0, hollow: false, name: '맨투맨' },
    { key: 'usual', x: 200.8, row: 0, hollow: true, name: '평소 사이즈 L' },
    { key: 'g7', x: 204.2, row: 1, hollow: false, name: '반팔티 오버' },
    { key: 'g6', x: 209.64, row: 2, hollow: false, name: '반팔티 레귤러' },
  ]);
});

test('U8 평소 사이즈만 쓴 바지는 추천 사이즈의 허벅지 단면을 보여 준다', () => {
  const chart: { label: string; values: Record<string, number> }[] = [
    { label: '30', values: { WAIST: 40, THIGH: 30 } },
    { label: '32', values: { WAIST: 42, THIGH: 31.5 } },
    { label: '34', values: { WAIST: 44 } },
  ];
  assert.deepEqual(thighNotes(['32'], chart), ['32 허벅지 단면 31.5cm']);
  assert.deepEqual(thighNotes(['30', '32'], chart), ['30 허벅지 단면 30.0cm', '32 허벅지 단면 31.5cm']);
  assert.deepEqual(thighNotes(['34'], chart), []);
  assert.deepEqual(thighNotes([], chart), []);
});

test('U9 선택지 묶음 이름과 인치 표기', () => {
  assert.equal(groupLabel('문자', ['M', 'L', 'XL']), '문자 (M~XL)');
  assert.equal(groupLabel('숫자', ['85', '90', '95', '100', '105', '110']), '숫자 (85~110)');
  assert.equal(groupLabel('숫자', []), '숫자');
  assert.equal(optionText('KR_BOTTOM_INCH', '32'), '32인치');
  assert.equal(optionText('KR_TOP_LETTER', 'L'), 'L');
});
