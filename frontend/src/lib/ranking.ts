import type { CategoryCode, ProductSummary } from './types.ts';

export type BestItem = { rank: number; product: ProductSummary; averageRating: number | null; reviewCount: number };
export type BestPage = { items: BestItem[]; page: number; totalPages: number };

export type PickReason = 'VIEWED' | 'POPULAR_CATEGORY';
export type PickItem = { product: ProductSummary; averageRating: number | null; reviewCount: number; isNew: boolean };
export type PickSection = {
  subType: string;
  subTypeName: string;
  category: CategoryCode;
  reason: PickReason;
  items: PickItem[];
};
export type Picks = { personalized: boolean; sections: PickSection[] };

export const PICKS_DESCRIPTION = '많이 팔린 상품은 빼고, 평이 좋은 상품과 새 상품을 골랐어요.';
export const RETRY_TEXT = '잠시 후 다시 시도해 주세요.';

const CATEGORY_NAMES: Record<CategoryCode, string> = { TOP: '상의', OUTER: '아우터', BOTTOM: '하의' };

/** 베스트의 조건은 주소에 담는다. 고르지 않은 조건과 1페이지는 생략한다. */
export function bestHref(query: { category?: string; subType?: string; page?: number }): string {
  const params = new URLSearchParams();
  if (query.category) {
    params.set('category', query.category);
  }
  if (query.subType) {
    params.set('subType', query.subType);
  }
  if (query.page && query.page > 1) {
    params.set('page', String(query.page));
  }
  const text = params.toString();
  return text ? `/best?${text}` : '/best';
}

/** 목적격 조사. 마지막 글자에 받침이 있으면 '을', 없거나 한글이 아니면 '를'. */
export function objectParticle(word: string): string {
  const code = word.charCodeAt(word.length - 1) - 0xac00;
  if (code < 0 || code > 11171) {
    return '를';
  }
  return code % 28 === 0 ? '를' : '을';
}

export function sectionTitle(section: PickSection): string {
  if (section.reason === 'VIEWED') {
    return `${section.subTypeName}${objectParticle(section.subTypeName)} 자주 보셔서`;
  }
  return `${CATEGORY_NAMES[section.category]}에서 많이 찾는 ${section.subTypeName}`;
}

/** 개인화되지 않았을 때 탭 위에 보이는 안내. */
export function picksGuide(personalized: boolean, loggedIn: boolean): string | null {
  if (personalized) {
    return null;
  }
  return loggedIn ? '상품을 둘러보면 취향에 맞춰 드려요' : '로그인하고 상품을 둘러보면 취향에 맞춰 드려요';
}

/** 후기가 없으면 아무것도 보이지 않는다. */
export function ratingText(averageRating: number | null, reviewCount: number): string | null {
  if (averageRating === null || reviewCount === 0) {
    return null;
  }
  return `★ ${averageRating.toFixed(1)} (${reviewCount})`;
}
