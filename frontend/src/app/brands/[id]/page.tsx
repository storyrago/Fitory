import { notFound } from 'next/navigation';
import LinkPills from '@/components/browse/LinkPills';
import LinkTabs from '@/components/browse/LinkTabs';
import Notice from '@/components/browse/Notice';
import PageTitle from '@/components/browse/PageTitle';
import Pagination from '@/components/Pagination';
import { buttonClass } from '@/components/ui/Button';
import ProductGrid from '@/components/ProductGrid';
import { CATEGORIES, isCategory } from '@/lib/categories';
import { brandHref, defaultSort, LIST_SORTS, pageParam, SEARCH_SORTS } from '@/lib/query';
import { ApiError, productApi } from '@/lib/server-api';
import type { Brand, ProductList } from '@/lib/types';

type Search = { category?: string; q?: string; sort?: string; page?: string };

/** 한 브랜드의 상품. 카테고리 탭, 브랜드 안 검색, 정렬. 카드와 상세의 브랜드명에서 온다. */
export default async function BrandPage({
  params,
  searchParams,
}: {
  params: Promise<{ id: string }>;
  searchParams: Promise<Search>;
}) {
  const { id } = await params;
  if (!/^\d{1,18}$/.test(id)) {
    notFound();
  }
  const brandId = Number(id);
  const sp = await searchParams;
  const q = (sp.q ?? '').trim() || undefined;
  const category = isCategory(sp.category) ? sp.category : undefined;
  const sort = sp.sort ?? defaultSort(q);
  const page = pageParam(sp.page);

  let brand: Brand;
  try {
    brand = await productApi<Brand>(`/api/brands/${brandId}`);
  } catch (e) {
    if (e instanceof ApiError && e.status === 404) {
      notFound();
    }
    throw e;
  }

  const query = new URLSearchParams({ brandId: String(brandId), sort, page: String(page) });
  if (category) {
    query.set('category', category);
  }
  if (q) {
    query.set('q', q);
  }
  let list: ProductList | null = null;
  let error: string | null = null;
  try {
    list = await productApi<ProductList>(`/api/products?${query}`);
  } catch (e) {
    if (!(e instanceof ApiError) || e.status !== 400) {
      throw e;
    }
    error = e.body?.fieldErrors[0]?.message ?? e.body?.message ?? '검색어를 확인해 주세요.';
  }

  return (
    <main>
      <PageTitle label="BRAND" title={brand.name} />

      <div className="flex flex-col gap-4 pt-6">
        <LinkTabs
          label="브랜드 카테고리"
          items={[
            { href: brandHref(brandId, { q }), label: '전체', active: !category },
            ...CATEGORIES.map((c) => ({
              href: brandHref(brandId, { q, category: c.code }),
              label: c.name,
              active: category === c.code,
            })),
          ]}
        />

        <form action={`/brands/${brandId}`} role="search" className="flex items-center gap-2">
          {category && <input type="hidden" name="category" value={category} />}
          <input
            type="search"
            name="q"
            aria-label="브랜드 안에서 검색"
            maxLength={50}
            defaultValue={q}
            className="h-[52px] w-[360px] rounded-md border border-hairline bg-white px-4 text-body focus:border-brand focus:outline-none"
          />
          <button type="submit" className={buttonClass('primary', 'w-60')}>
            검색
          </button>
        </form>

        <LinkPills
          label="정렬"
          items={(q ? SEARCH_SORTS : LIST_SORTS).map((s) => ({
            href: brandHref(brandId, { q, category, sort: s.code }),
            label: s.name,
            active: sort === s.code,
          }))}
        />
      </div>

      {error && <Notice>{error}</Notice>}
      {list && (
        <div className="flex flex-col gap-4 pt-6">
          <p className="text-small text-muted">상품 {list.totalCount.toLocaleString('ko-KR')}개</p>
          <ProductGrid items={list.items} empty={q ? '검색 결과가 없습니다' : '상품이 없습니다.'} />
          <Pagination
            page={page}
            totalPages={list.totalPages}
            href={(n) => brandHref(brandId, { q, category, sort, page: n })}
          />
        </div>
      )}
    </main>
  );
}
