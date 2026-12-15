import Link from 'next/link';
import { notFound } from 'next/navigation';
import Pagination from '@/components/Pagination';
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
      <h1>{brand.name}</h1>

      <nav aria-label="브랜드 카테고리" className="chips">
        <Link href={brandHref(brandId, { q })} aria-current={category ? undefined : 'true'}>
          전체
        </Link>
        {CATEGORIES.map((c) => (
          <Link
            key={c.code}
            href={brandHref(brandId, { q, category: c.code })}
            aria-current={category === c.code ? 'true' : undefined}
          >
            {c.name}
          </Link>
        ))}
      </nav>

      <form action={`/brands/${brandId}`} role="search" className="brand-search">
        {category && <input type="hidden" name="category" value={category} />}
        <input type="search" name="q" aria-label="브랜드 안에서 검색" maxLength={50} defaultValue={q} />
        <button type="submit">검색</button>
      </form>

      <nav aria-label="정렬" className="chips">
        {(q ? SEARCH_SORTS : LIST_SORTS).map((s) => (
          <Link
            key={s.code}
            href={brandHref(brandId, { q, category, sort: s.code })}
            aria-current={sort === s.code ? 'true' : undefined}
          >
            {s.name}
          </Link>
        ))}
      </nav>

      {error && <p className="notice">{error}</p>}
      {list && (
        <>
          <p>상품 {list.totalCount.toLocaleString('ko-KR')}개</p>
          <ProductGrid items={list.items} empty={q ? '검색 결과가 없습니다' : '상품이 없습니다.'} />
          <Pagination
            page={page}
            totalPages={list.totalPages}
            href={(n) => brandHref(brandId, { q, category, sort, page: n })}
          />
        </>
      )}
    </main>
  );
}
