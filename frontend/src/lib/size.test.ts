import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  basisText,
  cardTexts,
  differenceIntro,
  limitNotes,
  missingText,
  showsProfileLink,
  showsSummary,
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

test('U4 근거 문구: 구매한 옷 수와 평소 사이즈 사용 여부만 말한다', () => {
  assert.equal(basisText(rec({})), '구매한 옷 3벌 기준');
  assert.equal(basisText(rec({ basis: { garmentCount: 2, usesUsualSize: true } })), '구매한 옷 2벌과 평소 사이즈 기준');
  assert.equal(basisText(rec({ basis: { garmentCount: 0, usesUsualSize: true } })), '평소 사이즈 기준');
  assert.equal(basisText(rec({ basis: { garmentCount: 0, usesUsualSize: false } })), '');
  assert.equal(basisText(rec({ basis: null })), '');
});

test('U4b 비교하지 못한 항목은 어느 기록과도 비교하지 못한 부위이고, 평소 사이즈만이면 구매 기록 안내를 붙인다', () => {
  const missing = { missingItems: ['TOTAL_LENGTH', 'SHOULDER', 'SLEEVE'] };
  assert.equal(
    missingText(rec({ ...missing, basis: { garmentCount: 0, usesUsualSize: true } })),
    '평소 사이즈로는 비교하지 못한 항목: 총장, 어깨, 소매 · 구매 기록이 생기면 반영',
  );
  assert.equal(missingText(rec({ ...missing })), '어느 기록과도 비교하지 못한 항목: 총장, 어깨, 소매');
  assert.equal(
    missingText(rec({ ...missing, basis: { garmentCount: 1, usesUsualSize: true } })),
    '어느 기록과도 비교하지 못한 항목: 총장, 어깨, 소매',
  );
  assert.equal(missingText(rec({})), '');
});

test('U4c FREE 상품 cm 차이 앞의 말은 무엇과 비교했는지에 따라 다르다', () => {
  assert.equal(differenceIntro(rec({})), '이 상품이 구매한 옷보다');
  assert.equal(differenceIntro(rec({ basis: { garmentCount: 1, usesUsualSize: true } })), '이 상품이 구매한 옷과 평소 사이즈보다');
  assert.equal(differenceIntro(rec({ basis: { garmentCount: 0, usesUsualSize: true } })), '이 상품이 평소 사이즈보다');
  assert.equal(differenceIntro(rec({ basis: null })), '');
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

test('U6b 구매한 옷을 모두 뺀 사람에게는 입력 안내 대신 뺐다는 사실과 [바꾸기]를 보여 준다', () => {
  const noProfile = rec({ status: 'NO_DATA', sizes: [], basis: { garmentCount: 0, usesUsualSize: false }, noDataReason: 'NO_PROFILE' });
  assert.equal(noDataText('NO_PROFILE', true), '구매한 옷을 모두 추천에서 뺐습니다. [바꾸기]에서 다시 넣을 수 있습니다');
  assert.equal(noDataText('OUTER_NEEDS_PURCHASE', true), '구매한 옷을 모두 추천에서 뺐습니다. [바꾸기]에서 다시 넣을 수 있습니다');
  assert.equal(noDataText('NO_COMPARABLE_ITEMS', true), '비교할 수 있는 실측이 없어 추천하지 않습니다');
  assert.equal(showsChangeButton(noProfile, true), true);
  assert.equal(showsProfileLink(noProfile, true), false);
  assert.equal(showsProfileLink(noProfile, false), true);
});

test('U6c [바꾸기]의 작은 쪽·큰 쪽 수는 기준 옷이 있을 때만 보여 준다', () => {
  const summary = { smallerCount: 0, largerCount: 0, closestGarmentName: null };
  assert.equal(showsSummary(rec({ summary })), true);
  assert.equal(showsSummary(rec({ summary, basis: { garmentCount: 0, usesUsualSize: true } })), false);
  assert.equal(showsSummary(rec({ summary: null })), false);
});

test('U6d 한계 문구: 다른 종류 아우터, 밴딩 허리 바지', () => {
  const outer = rec({ category: 'OUTER' });
  const outerNote = '다른 종류의 아우터 기록이 섞여 있습니다. 패딩·점퍼·베스트처럼 종류마다 품이 달라 결과가 어긋날 수 있습니다';
  assert.deepEqual(limitNotes(outer, { category: 'OUTER', productSubType: 'PADDING', includedSubTypes: ['JACKET'] }), [outerNote]);
  assert.deepEqual(limitNotes(outer, { category: 'OUTER', productSubType: 'JACKET', includedSubTypes: ['JACKET'] }), []);
  assert.deepEqual(
    limitNotes(rec({ status: 'NO_DATA', category: 'OUTER' }), { category: 'OUTER', productSubType: 'PADDING', includedSubTypes: ['JACKET'] }),
    [],
  );

  const band = '밴딩 허리는 늘어나기 전 실측이라 허리 비교가 실제와 다를 수 있습니다';
  const bottom = rec({ category: 'BOTTOM' });
  assert.deepEqual(limitNotes(bottom, { category: 'BOTTOM', productSubType: 'TRAINING_PANTS', includedSubTypes: ['DENIM'] }), [band]);
  assert.deepEqual(limitNotes(bottom, { category: 'BOTTOM', productSubType: 'DENIM', includedSubTypes: ['TRAINING_PANTS'] }), [band]);
  assert.deepEqual(limitNotes(bottom, { category: 'BOTTOM', productSubType: 'DENIM', includedSubTypes: ['SLACKS'] }), []);
  assert.deepEqual(
    limitNotes(bottom, { category: 'BOTTOM', productSubType: 'TRAINING_PANTS', includedSubTypes: ['TRAINING_PANTS'] }),
    [],
  );
  const usualOnly = rec({ category: 'BOTTOM', basis: { garmentCount: 0, usesUsualSize: true } });
  assert.deepEqual(limitNotes(usualOnly, { category: 'BOTTOM', productSubType: 'TRAINING_PANTS', includedSubTypes: [] }), [band]);
  assert.deepEqual(limitNotes(usualOnly, { category: 'BOTTOM', productSubType: 'DENIM', includedSubTypes: [] }), []);
});

test('U7 사다리: 눈금 위치, 끝 밖 자르기, 겹치는 점은 윗줄로 올린다 (README 계산 예시)', () => {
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

test('U10 문구 매트릭스: 판정 × 근거 × 추천하지 않는 이유 × 구매한 옷 유무의 모든 조합에서 카드 글이 사실과 맞다', () => {
  const statuses = ['RECOMMENDED', 'CLOSE', 'TOO_SMALL', 'TOO_LARGE', 'SINGLE_SIZE', 'NO_DATA'] as const;
  const bases = [
    { garmentCount: 0, usesUsualSize: false },
    { garmentCount: 0, usesUsualSize: true },
    { garmentCount: 2, usesUsualSize: false },
    { garmentCount: 2, usesUsualSize: true },
  ];
  const reasons = [null, 'NO_PROFILE', 'OUTER_NEEDS_PURCHASE', 'NO_COMPARABLE_ITEMS'] as const;
  let checked = 0;
  for (const status of statuses) {
    for (const basis of bases) {
      for (const noDataReason of reasons) {
        // 서버는 NO_DATA일 때만 이유를 채우고, NO_DATA가 아니면 근거에 무엇이든 하나는 있다
        if ((status === 'NO_DATA') !== (noDataReason !== null)) continue;
        if (status !== 'NO_DATA' && basis.garmentCount === 0 && !basis.usesUsualSize) continue;
        for (const hasGarments of [false, true]) {
          // 기준 옷을 썼다면 그 카테고리에 구매한 옷이 있다
          if (basis.garmentCount > 0 && !hasGarments) continue;
          const r = rec({
            status,
            basis,
            noDataReason,
            sizes: status === 'CLOSE' ? ['M', 'L'] : status === 'NO_DATA' ? [] : ['L'],
            summary: status === 'NO_DATA' || status === 'SINGLE_SIZE' ? null : { smallerCount: 0, largerCount: 0, closestGarmentName: null },
            differences: status === 'SINGLE_SIZE' ? [{ item: 'CHEST', cm: 1.5 }] : [],
            missingItems: status === 'NO_DATA' ? [] : ['SLEEVE'],
          });
          const t = cardTexts(r, hasGarments);
          const all = [t.headline, t.basis, t.noData, t.differenceIntro, t.missing].join(' | ');
          const label = `${status} ${JSON.stringify(basis)} ${noDataReason} 옷 ${hasGarments}`;
          checked++;

          // 구매한 옷을 쓰지 않았으면 "구매한 옷 n벌"·"구매한 옷보다"라고 말하지 않는다
          if (basis.garmentCount === 0) {
            assert.doesNotMatch(all, /구매한 옷 \d|구매한 옷보다|구매한 옷과/, label);
          }
          // 평소 사이즈를 쓰지 않았으면 평소 사이즈를 근거로 말하지 않는다
          if (!basis.usesUsualSize && status !== 'NO_DATA') {
            assert.doesNotMatch(all, /평소 사이즈/, label);
          }
          // 추천하지 않을 때만 이유가 있고, 추천할 때만 근거가 있다
          assert.equal(t.noData !== '', status === 'NO_DATA', label);
          if (status !== 'NO_DATA') assert.notEqual(t.basis, '', label);
          // 구매한 옷이 있는데 추천하지 않으면 언제나 [바꾸기]로 되돌릴 수 있다
          if (status === 'NO_DATA' && hasGarments) assert.equal(t.changeButton, true, label);
          // 구매한 옷이 있는 사람에게 "구매 기록이 생기면", "평소 사이즈를 입력하면"이라고 하지 않는다
          if (hasGarments) assert.doesNotMatch(t.noData, /구매 기록이 생기면|평소 사이즈를 입력하면/, label);
          // 입력 링크는 구매한 옷도 평소 사이즈도 없는 NO_PROFILE에만
          assert.equal(t.profileLink, status === 'NO_DATA' && noDataReason === 'NO_PROFILE' && !hasGarments, label);
          // 작은 쪽·큰 쪽 수는 기준 옷을 셀 수 있을 때만
          if (t.summary) assert.ok(basis.garmentCount > 0, label);
          // FREE 상품만 cm 비교 문구가 있다
          assert.equal(t.differenceIntro !== '', status === 'SINGLE_SIZE', label);
        }
      }
    }
  }
  assert.equal(checked, 38, `조합 수 ${checked}`);
});
