import { Fragment } from 'react';
import ProductCard from '@/components/ProductCard';
import { RulerDivider } from '@/components/ui/RulerDivider';
import { SectionHeader } from '@/components/ui/SectionHeader';
import { CATEGORIES } from '@/lib/categories';
import { productListHref } from '@/lib/query';
import { ratingText } from '@/lib/ranking';
import { productApi } from '@/lib/server-api';
import type { ProductList } from '@/lib/types';

// 피그마 홈(6:8)은 카테고리마다 한 줄 5개다
const PREVIEW_COUNT = 5;

export default async function HomePage() {
  const lists = await Promise.all(
    CATEGORIES.map((c) => productApi<ProductList>(`/api/products?category=${c.code}&sort=latest&page=1`)),
  );
  return (
    <main className="flex flex-col gap-14">
      {CATEGORIES.map((c, i) => (
        <Fragment key={c.code}>
          {/* 피그마처럼 구분선은 화면 폭(1440) 전체에 긋는다 */}
          {i > 0 && <RulerDivider className="-mx-[120px] w-[1440px]" />}
          <section className="flex flex-col gap-5">
            <SectionHeader
              label={c.code}
              title={`${c.name} 신상품`}
              more={{ href: productListHref({ category: c.code }), text: '더 보기' }}
            />
            <ul className="grid grid-cols-5 gap-x-[15px] gap-y-10">
              {lists[i].items.slice(0, PREVIEW_COUNT).map((p) => (
                <ProductCard
                  key={p.id}
                  product={p}
                  rating={ratingText(p.ratingAverage, p.reviewCount)}
                  wish={{ wished: p.wished, wishCount: p.wishCount }}
                />
              ))}
            </ul>
          </section>
        </Fragment>
      ))}
    </main>
  );
}
