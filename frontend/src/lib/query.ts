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
