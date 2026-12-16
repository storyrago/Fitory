'use client';

import Link from 'next/link';
import { usePathname, useSearchParams } from 'next/navigation';
import { CATEGORIES } from '@/lib/categories';
import { productListHref } from '@/lib/query';

const ITEM = 'transition-colors hover:text-lime aria-[current=page]:text-lime';

/** 상단 메뉴 아랫줄. 지금 보고 있는 카테고리·베스트·이건 어때요?는 라임으로 칠한다. */
export default function HeaderNav() {
  const pathname = usePathname();
  const category = useSearchParams().get('category');
  const current = (on: boolean) => (on ? ('page' as const) : undefined);

  return (
    <div className="flex items-center gap-9 px-6 pt-3 pb-[18px] font-display text-[17px] font-bold">
      <nav aria-label="카테고리" className="flex gap-9">
        {CATEGORIES.map((c) => (
          <Link
            key={c.code}
            href={productListHref({ category: c.code })}
            aria-label={c.name}
            aria-current={current(pathname === '/products' && category === c.code)}
            className={ITEM}
          >
            {c.code}
          </Link>
        ))}
      </nav>
      <span aria-hidden="true" className="h-[18px] w-0.5 bg-white" />
      <nav aria-label="둘러보기" className="flex gap-9">
        <Link href="/best" aria-label="베스트" aria-current={current(pathname === '/best')} className={ITEM}>
          BEST
        </Link>
        <Link href="/picks" aria-label="이건 어때요?" aria-current={current(pathname === '/picks')} className={ITEM}>
          PICKS
        </Link>
      </nav>
    </div>
  );
}
