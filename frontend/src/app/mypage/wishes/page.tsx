import Pagination from '@/components/Pagination';
import ProductGrid from '@/components/ProductGrid';
import { requireMember } from '@/lib/auth';
import { pageParam } from '@/lib/query';
import { productApi } from '@/lib/server-api';
import type { ProductList } from '@/lib/types';

/** 찜 목록. 최근 찜한 순이고 판매가 멈춘 상품은 "판매 중지"로 보인다. 하트를 눌러 바로 풀 수 있다. */
export default async function MyWishesPage({ searchParams }: { searchParams: Promise<{ page?: string }> }) {
  const { page: pageValue } = await searchParams;
  const page = pageParam(pageValue);
  await requireMember(`/mypage/wishes?page=${page}`);
  const list = await productApi<ProductList>(`/api/me/wishes?page=${page}`);
  return (
    <main>
      <h1>찜 목록</h1>
      <p>찜한 상품 {list.totalCount.toLocaleString('ko-KR')}개</p>
      <ProductGrid items={list.items} empty="찜한 상품이 없습니다." />
      <Pagination page={page} totalPages={list.totalPages} href={(n) => `/mypage/wishes?page=${n}`} />
    </main>
  );
}
