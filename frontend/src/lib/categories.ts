import type { CategoryCode } from './types';

// 상단 메뉴는 product 서비스가 내려가 있어도 보여야 하므로 고정값으로 둔다
export const CATEGORIES: { code: CategoryCode; name: string }[] = [
  { code: 'TOP', name: '상의' },
  { code: 'OUTER', name: '아우터' },
  { code: 'BOTTOM', name: '하의' },
];

export function isCategory(value: string | undefined): value is CategoryCode {
  return CATEGORIES.some((c) => c.code === value);
}
