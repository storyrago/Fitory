import Link from 'next/link';
import { notFound, redirect } from 'next/navigation';
import Pagination from '@/components/Pagination';
import ProductGrid from '@/components/ProductGrid';
import { CATEGORIES, isCategory } from '@/lib/categories';
import { LIST_SORTS, productListHref } from '@/lib/query';
import { ApiError, productApi } from '@/lib/server-api';
import type { Category, ProductList } from '@/lib/types';

type Search = { category?: string; subType?: string; sort?: string; page?: string };

export default async function ProductsPage({ searchParams }: { searchParams: Promise<Search> }) {
  const sp = await searchParams;
  const category = sp.category;
  if (!isCategory(category)) {
    notFound();
  }
  const sort = sp.sort ?? 'latest';
  const base = { category, subType: sp.subType, sort };
  const pageText = sp.page ?? '1';
  // 숫자가 아니거나 1 미만인 페이지는 1페이지로 보낸다
  if (!/^\d{1,9}$/.test(pageText) || Number(pageText) < 1) {
    redirect(productListHref({ ...base, page: 1 }));
  }
  const page = Number(pageText);
  // 주소에 정렬이나 페이지가 빠져 있으면 모두 담긴 주소로 맞춘다
  if (sp.sort === undefined || sp.page === undefined) {
    redirect(productListHref({ ...base, page }));
  }

  const params = new URLSearchParams({ category, sort, page: String(page) });
  if (sp.subType) {
    params.set('subType', sp.subType);
  }
  let list: ProductList;
  let categories: Category[];
  try {
    [list, categories] = await Promise.all([
      productApi<ProductList>(`/api/products?${params}`),
      productApi<Category[]>('/api/categories'),
    ]);
  } catch (e) {
    // 없는 세부 유형이나 정렬 값
    if (e instanceof ApiError && e.status === 400) {
      notFound();
    }
    throw e;
  }
  // 전체 페이지 수를 넘은 페이지는 1페이지로 보낸다
  if (list.totalPages > 0 && page > list.totalPages) {
    redirect(productListHref({ ...base, page: 1 }));
  }

  const categoryName = CATEGORIES.find((c) => c.code === category)!.name;
  const subTypes = categories.find((c) => c.code === category)?.subTypes ?? [];

  return (
    <main>
      <h1>{categoryName}</h1>

      <nav aria-label="세부 유형" className="chips">
        <Link href={productListHref({ category, sort })} aria-current={sp.subType ? undefined : 'true'}>
          전체
        </Link>
        {subTypes.map((s) => (
          <Link
            key={s.code}
            href={productListHref({ category, subType: s.code, sort })}
            aria-current={sp.subType === s.code ? 'true' : undefined}
          >
            {s.name}
          </Link>
        ))}
      </nav>

      <nav aria-label="정렬" className="chips">
        {LIST_SORTS.map((s) => (
          <Link
            key={s.code}
            href={productListHref({ category, subType: sp.subType, sort: s.code })}
            aria-current={sort === s.code ? 'true' : undefined}
          >
            {s.name}
          </Link>
        ))}
      </nav>

      <p>상품 {list.totalCount.toLocaleString('ko-KR')}개</p>

      <ProductGrid items={list.items} empty="상품이 없습니다." />
      <Pagination page={page} totalPages={list.totalPages} href={(n) => productListHref({ ...base, page: n })} />
    </main>
  );
}
