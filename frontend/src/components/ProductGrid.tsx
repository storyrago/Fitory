import { ratingText } from '@/lib/ranking';
import type { ProductListItem } from '@/lib/types';
import { EmptyState } from './ui/EmptyState';
import ProductCard from './ProductCard';

/** 상품 목록·검색·브랜드·찜 목록이 함께 쓰는 카드 목록. 별점, 찜 수, 하트를 보인다. */
export default function ProductGrid({ items, empty }: { items: ProductListItem[]; empty: string }) {
  if (items.length === 0) {
    return <EmptyState illustration="hanger" message={empty} />;
  }
  return (
    <ul className="grid grid-cols-5 gap-x-[15px] gap-y-10">
      {items.map((p) => (
        <ProductCard
          key={p.id}
          product={p}
          rating={ratingText(p.ratingAverage, p.reviewCount)}
          wish={{ wished: p.wished, wishCount: p.wishCount }}
        />
      ))}
    </ul>
  );
}
