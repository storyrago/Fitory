import type { CategoryCode } from './types';

export type SizeSystem = 'KR_TOP_LETTER' | 'KR_TOP_NUMBER' | 'KR_BOTTOM_LETTER' | 'KR_BOTTOM_INCH';
export type Fit = 'SLIM' | 'REGULAR' | 'SEMI_OVER' | 'OVER';
export type FitPreference = 'SNUG' | 'ROOMY';
export type FitFeedback = 'LOOSE' | 'GOOD' | 'TIGHT';

export type SizeProfile = {
  topSystem: SizeSystem | null;
  topLabel: string | null;
  bottomSystem: SizeSystem | null;
  bottomLabel: string | null;
  usualFit: Fit | null;
};

/** 표기 체계별로 고를 수 있는 라벨. size_charts에 있는 것만 온다. */
export type SizeOptions = Partial<Record<SizeSystem, string[]>>;

export type RecommendationStatus =
  | 'RECOMMENDED'
  | 'CLOSE'
  | 'TOO_SMALL'
  | 'TOO_LARGE'
  | 'SINGLE_SIZE'
  | 'NO_DATA'
  | 'LOGIN_REQUIRED';
export type NoDataReason = 'NO_PROFILE' | 'NO_COMPARABLE_ITEMS';

export type LadderPoint = {
  garmentId: number | null;
  name: string;
  usualSize: boolean;
  sourceCategory: CategoryCode;
  position: number;
};
export type Ladder = { sizeLabels: string[]; position: number; points: LadderPoint[] };
export type RecommendationSummary = { smallerCount: number; largerCount: number; closestGarmentName: string | null };
export type SizeDifference = { item: string; cm: number };

export type RecommendationBasis = {
  garmentCount: number;
  usesUsualSize: boolean;
  crossCategoryShare: number;
  crossCategoryWarning: boolean;
};

export type Recommendation = {
  status: RecommendationStatus;
  category: CategoryCode | null;
  sizes: string[];
  preference: FitPreference | null;
  basis: RecommendationBasis | null;
  ladder: Ladder | null;
  summary: RecommendationSummary | null;
  differences: SizeDifference[];
  missingItems: string[];
  noDataReason: NoDataReason | null;
};

export type ReferenceGarment = {
  id: number;
  brandName: string;
  productName: string;
  sizeLabel: string;
  subType: string;
  fit: string;
  purchasedAt: string;
  remainingQuantity: number;
  included: boolean;
  fitFeedback: FitFeedback | null;
};

export type LadderTick = { label: string; x: number };
export type LadderDot = { key: string; x: number; row: number; hollow: boolean; triangle: boolean; name: string };

const CATEGORY: Record<CategoryCode, string> = { TOP: '상의', OUTER: '아우터', BOTTOM: '바지' };

// fit 값은 같고 바지만 이름이 다르다
const FIT_TOP: Record<Fit, string> = { SLIM: '슬림', REGULAR: '레귤러', SEMI_OVER: '세미오버', OVER: '오버' };
const FIT_BOTTOM: Record<Fit, string> = { SLIM: '슬림', REGULAR: '레귤러', SEMI_OVER: '세미와이드', OVER: '와이드' };

const ITEM: Record<string, string> = {
  TOTAL_LENGTH: '총장',
  SHOULDER: '어깨',
  CHEST: '가슴',
  SLEEVE: '소매',
  WAIST: '허리',
  HIP: '엉덩이',
  THIGH: '허벅지',
  RISE: '밑위',
  HEM: '밑단',
};

export const FIT_CHOICES: { value: Fit; label: string }[] = (['SLIM', 'REGULAR', 'SEMI_OVER', 'OVER'] as Fit[]).map(
  (value) => ({ value, label: FIT_TOP[value] }),
);

export const FIT_FEEDBACK_CHOICES: { value: FitFeedback; label: string }[] = [
  { value: 'LOOSE', label: '큼' },
  { value: 'GOOD', label: '잘 맞음' },
  { value: 'TIGHT', label: '작음' },
];

/** 핏 표시 버튼을 눌렀을 때 저장할 값. 선택된 버튼을 다시 누르면 지운다(null). */
export function nextFitFeedback(current: FitFeedback | null, clicked: FitFeedback): FitFeedback | null {
  return current === clicked ? null : clicked;
}

export const CROSS_CATEGORY_NOTE = '상의 기록 위주로 추정했어요. 아우터 종류에 따라 실제와 다를 수 있어요';

export const TOP_SYSTEMS: { system: SizeSystem; name: string }[] = [
  { system: 'KR_TOP_LETTER', name: '문자' },
  { system: 'KR_TOP_NUMBER', name: '숫자' },
];

export const BOTTOM_SYSTEMS: { system: SizeSystem; name: string }[] = [
  { system: 'KR_BOTTOM_INCH', name: '허리 인치' },
  { system: 'KR_BOTTOM_LETTER', name: '문자' },
];

/** 사다리 그림의 크기. 화면 좌표(px)이며 숫자로 표시되지 않는다. */
export const LADDER = { width: 320, pad: 24, rowGap: 12, minGap: 10 };

const LADDER_STATUSES: RecommendationStatus[] = ['RECOMMENDED', 'CLOSE', 'TOO_SMALL', 'TOO_LARGE'];

export function categoryLabel(category: CategoryCode): string {
  return CATEGORY[category];
}

/** 기준 옷 목록의 핏 이름. 상품 상세의 핏 표시는 product가 주는 fitName을 그대로 쓴다. */
export function fitLabel(category: CategoryCode, fit: string): string {
  const names = category === 'BOTTOM' ? FIT_BOTTOM : FIT_TOP;
  return names[fit as Fit] ?? fit;
}

export function itemLabel(item: string): string {
  return ITEM[item] ?? item;
}

export function optionText(system: SizeSystem, label: string): string {
  return system === 'KR_BOTTOM_INCH' ? `${label}인치` : label;
}

/** 선택지 묶음 이름. 라벨 범위를 붙인다(예: "문자 (M~XL)"). */
export function groupLabel(name: string, labels: string[]): string {
  return labels.length === 0 ? name : `${name} (${labels[0]}~${labels[labels.length - 1]})`;
}

/** 표기 체계와 라벨을 select 값 하나로 묶는다. 둘 중 하나라도 없으면 "선택 안 함"(빈 값)이다. */
export function encodeChoice(system: SizeSystem | null, label: string | null): string {
  return system && label ? `${system}:${label}` : '';
}

export function decodeChoice(value: string): { system: SizeSystem; label: string } | null {
  const at = value.indexOf(':');
  if (at <= 0) {
    return null;
  }
  return { system: value.slice(0, at) as SizeSystem, label: value.slice(at + 1) };
}

/** PUT /api/sizes/profile 본문. 고르지 않은 항목은 null이다. */
export function profileBody(top: string, bottom: string, usualFit: Fit | ''): SizeProfile {
  const t = decodeChoice(top);
  const b = decodeChoice(bottom);
  return {
    topSystem: t?.system ?? null,
    topLabel: t?.label ?? null,
    bottomSystem: b?.system ?? null,
    bottomLabel: b?.label ?? null,
    usualFit: usualFit === '' ? null : usualFit,
  };
}

/** 사다리 그림이 있는 판정인가. */
export function isLadderStatus(status: RecommendationStatus): boolean {
  return LADDER_STATUSES.includes(status);
}

/** 근소할 때 저장된 선호 쪽 사이즈. 딱 맞게는 작은 쪽, 넉넉하게는 큰 쪽이다. */
export function preferredSize(rec: Recommendation): string | null {
  if (rec.status !== 'CLOSE' || rec.sizes.length < 2) {
    return null;
  }
  if (rec.preference === 'SNUG') {
    return rec.sizes[0];
  }
  if (rec.preference === 'ROOMY') {
    return rec.sizes[1];
  }
  return null;
}

/** 사다리 눈금에서 굵게 보여 줄 사이즈. */
export function highlightedSizes(rec: Recommendation): string[] {
  if (rec.status === 'RECOMMENDED') {
    return rec.sizes;
  }
  if (rec.status === 'CLOSE') {
    const preferred = preferredSize(rec);
    return preferred ? [preferred] : rec.sizes;
  }
  return [];
}

/** 카드 첫 줄의 판정 부분. */
export function headline(rec: Recommendation): string {
  switch (rec.status) {
    case 'RECOMMENDED':
      return `추천 ${rec.sizes[0]}`;
    case 'CLOSE': {
      const choices = `${rec.sizes[0]} 또는 ${rec.sizes[1]}`;
      const preferred = preferredSize(rec);
      return preferred ? `추천 ${preferred} (${choices})` : choices;
    }
    case 'TOO_SMALL':
      return '가장 큰 사이즈도 작음';
    case 'TOO_LARGE':
      return '가장 작은 사이즈도 큼';
    case 'SINGLE_SIZE':
      return '사이즈가 하나인 상품';
    default:
      return '';
  }
}

/**
 * 카드 첫 줄의 근거 부분. 개수는 말하지 않는다. memberName을 불러오지 못했으면 이름 없이 말한다.
 * 평소 사이즈만 쓴 경우 반영하지 못한 부위는 missingText가 따로 알린다.
 */
export function basisText(rec: Recommendation, memberName: string | null = null): string {
  const basis = rec.basis;
  if (!basis) {
    return '';
  }
  const whose = memberName ? `${memberName}님의 ` : '';
  if (basis.garmentCount > 0) {
    return `${whose}구매 기록을 분석했어요`;
  }
  return basis.usesUsualSize ? `${whose}평소 사이즈로 추정했어요` : '';
}

/** 아우터를 상의 기록 위주로 추정했을 때 붙이는 주의 문구. 판정은 size가 하고(crossCategoryWarning) 화면은 따르기만 한다. */
export function crossCategoryNote(rec: Recommendation): string {
  if (!isLadderStatus(rec.status) && rec.status !== 'SINGLE_SIZE') {
    return '';
  }
  return rec.basis?.crossCategoryWarning ? CROSS_CATEGORY_NOTE : '';
}

/** 기준 옷 없이 평소 사이즈만 썼는가. */
export function usesUsualSizeOnly(rec: Recommendation): boolean {
  return rec.basis !== null && rec.basis.garmentCount === 0 && rec.basis.usesUsualSize;
}

/**
 * 비교하지 못한 부위. missingItems는 쓰인 기록 중 어느 것과도 비교하지 못한 부위만 담는다.
 * 한 벌이라도 비교한 부위는 여기 나오지 않는다.
 */
export function missingText(rec: Recommendation): string {
  const missing = rec.missingItems ?? [];
  if (missing.length === 0) {
    return '';
  }
  const items = missing.map(itemLabel).join(', ');
  return usesUsualSizeOnly(rec)
    ? `평소 사이즈로는 비교하지 못한 항목: ${items} · 구매 기록이 생기면 반영`
    : `어느 기록과도 비교하지 못한 항목: ${items}`;
}

/** FREE 상품의 cm 차이 앞에 붙는 말. 무엇과 비교했는지는 근거에 따라 다르다. */
export function differenceIntro(rec: Recommendation): string {
  const basis = rec.basis;
  if (!basis || basis.garmentCount === 0) {
    return basis?.usesUsualSize ? '이 상품이 평소 사이즈보다' : '';
  }
  return basis.usesUsualSize ? '이 상품이 구매한 옷과 평소 사이즈보다' : '이 상품이 구매한 옷보다';
}

function cmText(value: number): string {
  return Number.isInteger(value) ? String(value) : value.toFixed(1);
}

/** FREE 상품의 cm 차이. 양수는 이 상품이 구매한 옷보다 크다는 뜻이다. */
export function differenceText(d: SizeDifference): string {
  if (d.cm === 0) {
    return `${itemLabel(d.item)} 차이 없음`;
  }
  const sign = d.cm > 0 ? '+' : '-';
  return `${itemLabel(d.item)} 약 ${sign}${cmText(Math.abs(d.cm))}cm`;
}

export function summaryText(summary: RecommendationSummary): string {
  return `작은 쪽 ${summary.smallerCount}벌 / 큰 쪽 ${summary.largerCount}벌`;
}

/** [바꾸기]의 "작은 쪽 n벌 / 큰 쪽 m벌"을 보여 줄지. 기준 옷 없이 평소 사이즈만 썼으면 셀 옷이 없다. */
export function showsSummary(rec: Recommendation): boolean {
  return rec.summary !== null && (rec.basis?.garmentCount ?? 0) > 0;
}

/**
 * 추천하지 않는 이유. hasGarments는 이 카테고리에 구매한 옷이 있는지(추천에서 뺀 옷 포함)다.
 * 옷이 있는데 후보가 비었다면 모두 추천에서 뺀 것이다.
 */
export function noDataText(reason: NoDataReason | null, hasGarments = false): string {
  if (hasGarments && reason === 'NO_PROFILE') {
    return '구매한 옷을 모두 추천에서 뺐습니다. [바꾸기]에서 다시 넣을 수 있습니다';
  }
  return reason === 'NO_PROFILE'
    ? '평소 사이즈를 입력하면 추천합니다'
    : '비교할 수 있는 실측이 없어 추천하지 않습니다';
}

/** 평소 사이즈 입력 링크를 보여 줄지. 구매한 옷을 모두 뺀 사람에게는 [바꾸기]를 먼저 안내한다. */
export function showsProfileLink(rec: Recommendation, hasGarments = false): boolean {
  return rec.status === 'NO_DATA' && rec.noDataReason === 'NO_PROFILE' && !hasGarments;
}

/**
 * [바꾸기]를 보여 줄지. 기준 옷을 모두 뺀 사람이 다시 넣을 수 있도록 추천하지 않는 경우에도 보여 준다.
 * 구매한 옷이 하나도 없는 NO_PROFILE과 비로그인에는 보여 주지 않는다.
 */
export function showsChangeButton(rec: Recommendation, hasGarments = false): boolean {
  if (rec.status === 'LOGIN_REQUIRED') {
    return false;
  }
  return !(rec.status === 'NO_DATA' && rec.noDataReason === 'NO_PROFILE' && !hasGarments);
}

/** 한계 문구를 고르는 데 쓰는, 추천에 쓰인 기준 옷의 세부 유형. */
export type LimitContext = { category: CategoryCode; productSubType: string; includedSubTypes: string[] };

const BANDING_SUB_TYPE = 'TRAINING_PANTS';

/**
 * 규칙이 보정하지 못하는 조합이면 카드 아래에 붙일 한계 문구. 추천은 그대로 보여 주고 문구만 더한다.
 * - 아우터: 기준 옷 중 세부 유형이 다른 옷이 있으면 종류마다 품이 달라 결과가 어긋날 수 있다.
 * - 바지: 보는 상품이나 기준 옷 중 한쪽만 밴딩 허리(트레이닝 팬츠)이거나, 평소 사이즈로 트레이닝 팬츠를 보면
 *   늘어나기 전 허리 실측을 비교한 것이다.
 */
export function limitNotes(rec: Recommendation, ctx: LimitContext): string[] {
  if (!isLadderStatus(rec.status) && rec.status !== 'SINGLE_SIZE') {
    return [];
  }
  const notes: string[] = [];
  if (ctx.category === 'OUTER' && ctx.includedSubTypes.some((s) => s !== ctx.productSubType)) {
    notes.push('다른 종류의 아우터 기록이 섞여 있습니다. 패딩·점퍼·베스트처럼 종류마다 품이 달라 결과가 어긋날 수 있습니다');
  }
  if (ctx.category === 'BOTTOM') {
    const productBanding = ctx.productSubType === BANDING_SUB_TYPE;
    const mixed = ctx.includedSubTypes.some((s) => (s === BANDING_SUB_TYPE) !== productBanding);
    const usualOnBanding = productBanding && (rec.basis?.usesUsualSize ?? false);
    if (mixed || usualOnBanding) {
      notes.push('밴딩 허리는 늘어나기 전 실측이라 허리 비교가 실제와 다를 수 있습니다');
    }
  }
  return notes;
}

export function garmentLabel(g: ReferenceGarment): string {
  return `${g.brandName} ${g.productName} (${g.sizeLabel})`;
}

/** 평소 사이즈만으로 바지를 추천할 때, 추천 사이즈의 허벅지 단면을 보여 준다. */
export function thighNotes(sizes: string[], chart: { label: string; values: Record<string, number> }[]): string[] {
  return sizes.flatMap((size) => {
    const thigh = chart.find((row) => row.label === size)?.values.THIGH;
    return thigh === undefined ? [] : [`${size} 허벅지 단면 ${thigh.toFixed(1)}cm`];
  });
}

function round2(value: number): number {
  return Math.round(value * 100) / 100;
}

/** 사다리 위치(0 = 가장 작은 사이즈)를 그림의 x 좌표로 바꾼다. 끝 사이즈에서 반 칸 넘게 벗어나면 끝에 붙인다. */
export function ladderX(position: number, count: number, width = LADDER.width): number {
  const step = (width - 2 * LADDER.pad) / count;
  const clamped = Math.min(Math.max(position, -0.5), count - 0.5);
  return round2(LADDER.pad + (clamped + 0.5) * step);
}

export function ladderTicks(labels: string[], width = LADDER.width): LadderTick[] {
  return labels.map((label, i) => ({ label, x: ladderX(i, labels.length, width) }));
}

/**
 * 옷 한 벌당 점 하나. 가까운 점끼리 겹치지 않게 윗줄로 올린다. 위치가 작은 것부터 돌려준다.
 * 보고 있는 상품과 카테고리가 다른 구매 기록(아우터를 볼 때의 상의)은 세모로 그린다. 평소 사이즈는 빈 점이다.
 */
export function ladderDots(ladder: Ladder, category: CategoryCode, width = LADDER.width): LadderDot[] {
  const count = ladder.sizeLabels.length;
  const rowEnds: number[] = [];
  return [...ladder.points]
    .sort((a, b) => a.position - b.position)
    .map((point) => {
      const x = ladderX(point.position, count, width);
      let row = rowEnds.findIndex((end) => x - end >= LADDER.minGap);
      if (row === -1) {
        row = rowEnds.length;
        rowEnds.push(x);
      } else {
        rowEnds[row] = x;
      }
      return {
        key: point.usualSize ? 'usual' : `g${point.garmentId}`,
        x,
        row,
        hollow: point.usualSize,
        triangle: !point.usualSize && point.sourceCategory !== category,
        name: point.name,
      };
    });
}

/** 카드에 보이는 글을 한곳에서 정한다. 화면과 문구 매트릭스 테스트가 같이 쓴다. */
export type CardTexts = {
  headline: string;
  basis: string;
  crossCategoryNote: string;
  noData: string;
  changeButton: boolean;
  profileLink: boolean;
  summary: boolean;
  differenceIntro: string;
  missing: string;
};

export function cardTexts(rec: Recommendation, hasGarments: boolean, memberName: string | null = null): CardTexts {
  const noData = rec.status === 'NO_DATA';
  return {
    headline: headline(rec),
    basis: noData ? '' : basisText(rec, memberName),
    crossCategoryNote: crossCategoryNote(rec),
    noData: noData ? noDataText(rec.noDataReason, hasGarments) : '',
    changeButton: showsChangeButton(rec, hasGarments),
    profileLink: showsProfileLink(rec, hasGarments),
    summary: !noData && showsSummary(rec),
    differenceIntro: rec.status === 'SINGLE_SIZE' && (rec.differences ?? []).length > 0 ? differenceIntro(rec) : '',
    missing: noData ? '' : missingText(rec),
  };
}
