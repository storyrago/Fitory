import Link from 'next/link';
import { notFound } from 'next/navigation';
import ProductCard from '@/components/ProductCard';
import { CATEGORIES, isCategory } from '@/lib/categories';
import { pageWindow } from '@/lib/query';
import { bestHref, ratingText, RETRY_TEXT, type BestPage } from '@/lib/ranking';
import { ApiError, productApi, rankingApi } from '@/lib/server-api';
import type { Category } from '@/lib/types';

type Search = { category?: string; subType?: string; page?: string };

export default async function BestPageView({ searchParams }: { searchParams: Promise<Search> }) {
  const sp = await searchParams;
  if (sp.category !== undefined && !isCategory(sp.category)) {
    notFound();
  }
  const category = isCategory(sp.category) ? sp.category : undefined;
  const pageText = sp.page ?? '1';
  if (!/^\d{1,9}$/.test(pageText)) {
    notFound();
  }
  const page = Number(pageText);

  const params = new URLSearchParams({ page: String(page) });
  if (category) {
    params.set('category', category);
  }
  if (sp.subType) {
    params.set('subType', sp.subType);
  }
  // ranking이 아직 동기화하지 못했거나 product가 응답하지 않으면 503이다. 화면은 안내만 보인다
  let best: BestPage | null = null;
  try {
    best = await rankingApi<BestPage>(`/api/rankings?${params}`);
  } catch (e) {
    if (e instanceof ApiError && e.status === 400) {
      notFound();
    }
    if (!(e instanceof ApiError && e.status === 503)) {
      throw e;
    }
  }

  // 세부 유형 칩은 product의 코드 표에서 받는다. 받지 못하면 칩 없이 보인다
  let subTypes: { code: string; name: string }[] = [];
  if (category) {
    try {
      const categories = await productApi<Category[]>('/api/categories');
      subTypes = categories.find((c) => c.code === category)?.subTypes ?? [];
    } catch {
      subTypes = [];
    }
  }

  return (
    <main>
      <h1>베스트</h1>
      <p className="description">최근 30일 동안 많이 팔린 상품이에요.</p>

      <nav aria-label="베스트 카테고리" className="chips">
        <Link href={bestHref({})} aria-current={category ? undefined : 'true'}>
          전체
        </Link>
        {CATEGORIES.map((c) => (
          <Link key={c.code} href={bestHref({ category: c.code })} aria-current={category === c.code ? 'true' : undefined}>
            {c.name}
          </Link>
        ))}
      </nav>

      {category && subTypes.length > 0 && (
        <nav aria-label="세부 유형" className="chips">
          <Link href={bestHref({ category })} aria-current={sp.subType ? undefined : 'true'}>
            전체
          </Link>
          {subTypes.map((s) => (
            <Link
              key={s.code}
              href={bestHref({ category, subType: s.code })}
              aria-current={sp.subType === s.code ? 'true' : undefined}
            >
              {s.name}
            </Link>
          ))}
        </nav>
      )}

      {best === null ? (
        <p className="notice">{RETRY_TEXT}</p>
      ) : best.items.length === 0 ? (
        <p className="notice">상품이 없습니다.</p>
      ) : (
        <ul className="grid">
          {best.items.map((item) => (
            <ProductCard
              key={item.product.id}
              product={item.product}
              rank={item.rank}
              rating={ratingText(item.averageRating, item.reviewCount)}
            />
          ))}
        </ul>
      )}

      {best !== null && best.totalPages > 1 && (
        <nav aria-label="페이지" className="pagination">
          {page > 1 && <Link href={bestHref({ category, subType: sp.subType, page: page - 1 })}>이전</Link>}
          {pageWindow(page, best.totalPages).map((n) => (
            <Link
              key={n}
              href={bestHref({ category, subType: sp.subType, page: n })}
              aria-current={n === page ? 'page' : undefined}
            >
              {n}
            </Link>
          ))}
          {page < best.totalPages && (
            <Link href={bestHref({ category, subType: sp.subType, page: page + 1 })}>다음</Link>
          )}
        </nav>
      )}
    </main>
  );
}
