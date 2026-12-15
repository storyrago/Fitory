import Pagination from '@/components/Pagination';
import ProductCard from '@/components/ProductCard';
import { MyPageHeading, MyPageLayout } from '@/components/mypage/MyPageLayout';
import { EmptyState } from '@/components/ui/EmptyState';
import { requireMember } from '@/lib/auth';
import { pageParam } from '@/lib/query';
import { ratingText } from '@/lib/ranking';
import { productApi } from '@/lib/server-api';
import type { ProductList } from '@/lib/types';

/**
 * 찜 목록(피그마 My Wishes 40:4351, 빈 상태 40:12372). 최근 찜한 순이고 판매가 멈춘 상품은 "판매 중지"로 보인다.
 * 하트를 눌러 바로 풀 수 있다. 본문 폭이 972라 ProductGrid(5열) 대신 4열로 카드를 놓는다.
 */
export default async function MyWishesPage({ searchParams }: { searchParams: Promise<{ page?: string }> }) {
  const { page: pageValue } = await searchParams;
  const page = pageParam(pageValue);
  await requireMember(`/mypage/wishes?page=${page}`);
  const list = await productApi<ProductList>(`/api/me/wishes?page=${page}`);
  return (
    <MyPageLayout active="wishes">
      <MyPageHeading label="WISH" title="찜 목록" />
      <p className="text-small text-muted">찜한 상품 {list.totalCount.toLocaleString('ko-KR')}개</p>
      {list.items.length === 0 ? (
        <EmptyState illustration="heart-tape" message="찜한 상품이 없습니다." />
      ) : (
        <ul className="grid grid-cols-4 gap-x-5 gap-y-10">
          {list.items.map((p) => (
            <ProductCard key={p.id} product={p} rating={ratingText(p.ratingAverage, p.reviewCount)}
                         wish={{ wished: p.wished, wishCount: p.wishCount }} />
          ))}
        </ul>
      )}
      <Pagination page={page} totalPages={list.totalPages} href={(n) => `/mypage/wishes?page=${n}`} />
    </MyPageLayout>
  );
}
