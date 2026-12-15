export type ListQuery = { category: string; subType?: string; sort?: string; page?: number };

/** 상품 목록의 조건은 모두 주소에 담는다. 조건을 바꾸는 것은 링크 이동이다. */
export function productListHref(query: ListQuery): string {
  const params = new URLSearchParams({ category: query.category });
  if (query.subType) {
    params.set('subType', query.subType);
  }
  params.set('sort', query.sort ?? 'latest');
  params.set('page', String(query.page ?? 1));
  return `/products?${params}`;
}

/** 현재 페이지 주변의 페이지 번호를 최대 다섯 개 돌려준다. */
export function pageWindow(current: number, total: number): number[] {
  const size = 5;
  const start = Math.max(1, Math.min(current - 2, total - size + 1));
  const end = Math.min(total, start + size - 1);
  const pages: number[] = [];
  for (let page = start; page <= end; page++) {
    pages.push(page);
  }
  return pages;
}

export type Sort = { code: string; name: string };

export const LIST_SORTS: Sort[] = [
  { code: 'latest', name: '최신순' },
  { code: 'price_asc', name: '낮은 가격순' },
  { code: 'price_desc', name: '높은 가격순' },
  { code: 'discount_desc', name: '할인율순' },
  { code: 'sales_desc', name: '판매량순' },
  { code: 'rating_desc', name: '별점순' },
  { code: 'wish_desc', name: '찜 많은순' },
];

/** 관련도순은 검색어가 있을 때만 쓴다. */
export const SEARCH_SORTS: Sort[] = [{ code: 'relevance', name: '관련도순' }, ...LIST_SORTS];

/** 검색어가 있으면 관련도순, 없으면 최신순. API의 기본값과 같다. */
export function defaultSort(q: string | undefined): string {
  return q ? 'relevance' : 'latest';
}

/** 주소의 페이지 값. 숫자가 아니거나 1보다 작으면 1이다. */
export function pageParam(value: string | undefined): number {
  if (!value || !/^\d{1,9}$/.test(value) || Number(value) < 1) {
    return 1;
  }
  return Number(value);
}

export type FindQuery = { q?: string; category?: string; sort?: string; page?: number };

/** 검색어·카테고리·정렬·페이지를 담는다. 고르지 않은 카테고리, 기본 정렬, 1페이지는 생략한다. */
function findParams(query: FindQuery): URLSearchParams {
  const params = new URLSearchParams();
  if (query.q) {
    params.set('q', query.q);
  }
  if (query.category) {
    params.set('category', query.category);
  }
  if (query.sort && query.sort !== defaultSort(query.q)) {
    params.set('sort', query.sort);
  }
  if (query.page && query.page > 1) {
    params.set('page', String(query.page));
  }
  return params;
}

export function searchHref(query: FindQuery & { q: string }): string {
  return `/search?${findParams(query)}`;
}

export function brandHref(brandId: number, query: FindQuery): string {
  const text = findParams(query).toString();
  return text ? `/brands/${brandId}?${text}` : `/brands/${brandId}`;
}
