import Link from 'next/link';
import Pagination from '@/components/Pagination';
import ProductGrid from '@/components/ProductGrid';
import { CATEGORIES, isCategory } from '@/lib/categories';
import { pageParam, SEARCH_SORTS, searchHref } from '@/lib/query';
import { ApiError, productApi } from '@/lib/server-api';
import type { ProductList } from '@/lib/types';

type Search = { q?: string; category?: string; sort?: string; page?: string };

/** 검색 결과. 카테고리로 좁히고 정렬을 바꾼다. 기본은 관련도순이다. */
export default async function SearchPage({ searchParams }: { searchParams: Promise<Search> }) {
  const sp = await searchParams;
  const q = (sp.q ?? '').trim();
  if (!q) {
    return (
      <main>
        <h1>검색</h1>
        <p className="notice">검색어를 입력해 주세요.</p>
      </main>
    );
  }
  const category = isCategory(sp.category) ? sp.category : undefined;
  const sort = sp.sort ?? 'relevance';
  const page = pageParam(sp.page);
  const base = { q, category, sort };

  const params = new URLSearchParams({ q, sort, page: String(page) });
  if (category) {
    params.set('category', category);
  }
  let list: ProductList;
  try {
    list = await productApi<ProductList>(`/api/products?${params}`);
  } catch (e) {
    // 50자·5단어 초과, 글자 없는 검색어, 없는 정렬 값
    if (e instanceof ApiError && e.status === 400) {
      return (
        <main>
          <h1>‘{q}’ 검색 결과</h1>
          <p className="notice">{e.body?.fieldErrors[0]?.message ?? e.body?.message ?? '검색어를 확인해 주세요.'}</p>
        </main>
      );
    }
    throw e;
  }

  return (
    <main>
      <h1>‘{q}’ 검색 결과</h1>

      <nav aria-label="검색 카테고리" className="chips">
        <Link href={searchHref({ q, sort })} aria-current={category ? undefined : 'true'}>
          전체
        </Link>
        {CATEGORIES.map((c) => (
          <Link
            key={c.code}
            href={searchHref({ q, category: c.code, sort })}
            aria-current={category === c.code ? 'true' : undefined}
          >
            {c.name}
          </Link>
        ))}
      </nav>

      <nav aria-label="정렬" className="chips">
        {SEARCH_SORTS.map((s) => (
          <Link
            key={s.code}
            href={searchHref({ q, category, sort: s.code })}
            aria-current={sort === s.code ? 'true' : undefined}
          >
            {s.name}
          </Link>
        ))}
      </nav>

      <p>상품 {list.totalCount.toLocaleString('ko-KR')}개</p>
      <ProductGrid items={list.items} empty="검색 결과가 없습니다" />
      <Pagination page={page} totalPages={list.totalPages} href={(n) => searchHref({ ...base, page: n })} />
    </main>
  );
}
