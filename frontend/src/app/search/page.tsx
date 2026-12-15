import LinkTabs from '@/components/browse/LinkTabs';
import Notice from '@/components/browse/Notice';
import PageTitle from '@/components/browse/PageTitle';
import ResultBar from '@/components/browse/ResultBar';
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
        <PageTitle label="SEARCH" title="검색" />
        <Notice>검색어를 입력해 주세요.</Notice>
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
          <PageTitle label="SEARCH" title={`‘${q}’ 검색 결과`} />
          <Notice>{e.body?.fieldErrors[0]?.message ?? e.body?.message ?? '검색어를 확인해 주세요.'}</Notice>
        </main>
      );
    }
    throw e;
  }

  return (
    <main>
      <PageTitle label="SEARCH" title={`‘${q}’ 검색 결과`} />
      <div className="pt-4">
        <LinkTabs
          label="검색 카테고리"
          underline
          items={[
            { href: searchHref({ q, sort }), label: '전체', active: !category },
            ...CATEGORIES.map((c) => ({
              href: searchHref({ q, category: c.code, sort }),
              label: c.name,
              active: category === c.code,
            })),
          ]}
        />
      </div>
      <ResultBar
        count={list.totalCount}
        sorts={SEARCH_SORTS.map((s) => ({
          href: searchHref({ q, category, sort: s.code }),
          label: s.name,
          active: sort === s.code,
        }))}
      />
      <div className="pt-2 pb-6">
        <ProductGrid items={list.items} empty="검색 결과가 없습니다" />
      </div>
      <Pagination page={page} totalPages={list.totalPages} href={(n) => searchHref({ ...base, page: n })} />
    </main>
  );
}
