import { notFound } from 'next/navigation';
import LinkPills from '@/components/browse/LinkPills';
import LinkTabs from '@/components/browse/LinkTabs';
import Notice from '@/components/browse/Notice';
import PageTitle from '@/components/browse/PageTitle';
import Pagination from '@/components/Pagination';
import ProductCard from '@/components/ProductCard';
import { EmptyState } from '@/components/ui/EmptyState';
import { CATEGORIES, isCategory } from '@/lib/categories';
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
      <PageTitle label="BEST" title="베스트" subtitle="최근 30일 동안 많이 팔린 상품이에요." />

      <div className="flex flex-col gap-4 pt-6">
        <LinkTabs
          label="베스트 카테고리"
          items={[
            { href: bestHref({}), label: '전체', active: !category },
            ...CATEGORIES.map((c) => ({
              href: bestHref({ category: c.code }),
              label: c.name,
              active: category === c.code,
            })),
          ]}
        />
        {category && subTypes.length > 0 && (
          <LinkPills
            label="세부 유형"
            items={[
              { href: bestHref({ category }), label: '전체', active: !sp.subType },
              ...subTypes.map((s) => ({
                href: bestHref({ category, subType: s.code }),
                label: s.name,
                active: sp.subType === s.code,
              })),
            ]}
          />
        )}
      </div>

      <div className="pt-6">
        {best === null ? (
          <Notice>{RETRY_TEXT}</Notice>
        ) : best.items.length === 0 ? (
          <EmptyState illustration="star" message="상품이 없습니다." />
        ) : (
          <ul className="grid grid-cols-5 gap-x-[15px] gap-y-10">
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
      </div>

      {best !== null && (
        <Pagination
          page={page}
          totalPages={best.totalPages}
          href={(n) => bestHref({ category, subType: sp.subType, page: n })}
        />
      )}
    </main>
  );
}
