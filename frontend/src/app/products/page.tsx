import Link from 'next/link';
import { notFound, redirect } from 'next/navigation';
import ProductCard from '@/components/ProductCard';
import { CATEGORIES, isCategory } from '@/lib/categories';
import { pageWindow, productListHref } from '@/lib/query';
import { ApiError, productApi } from '@/lib/server-api';
import type { Category, ProductList } from '@/lib/types';

const SORTS = [
  { code: 'latest', name: '최신순' },
  { code: 'price_asc', name: '낮은 가격순' },
  { code: 'price_desc', name: '높은 가격순' },
  { code: 'discount_desc', name: '할인율순' },
  { code: 'sales_desc', name: '판매량순' },
];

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
        {SORTS.map((s) => (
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

      {list.items.length === 0 ? (
        <p className="notice">상품이 없습니다.</p>
      ) : (
        <ul className="grid">
          {list.items.map((p) => (
            <ProductCard key={p.id} product={p} />
          ))}
        </ul>
      )}

      <nav aria-label="페이지" className="pagination">
        {page > 1 && <Link href={productListHref({ ...base, page: page - 1 })}>이전</Link>}
        {pageWindow(page, list.totalPages).map((n) => (
          <Link key={n} href={productListHref({ ...base, page: n })} aria-current={n === page ? 'page' : undefined}>
            {n}
          </Link>
        ))}
        {page < list.totalPages && <Link href={productListHref({ ...base, page: page + 1 })}>다음</Link>}
      </nav>
    </main>
  );
}
