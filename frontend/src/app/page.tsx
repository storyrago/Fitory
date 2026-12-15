import { Fragment } from 'react';
import ProductCard from '@/components/ProductCard';
import { RulerDivider } from '@/components/ui/RulerDivider';
import { SectionHeader } from '@/components/ui/SectionHeader';
import { CATEGORIES } from '@/lib/categories';
import { productListHref } from '@/lib/query';
import { productApi } from '@/lib/server-api';
import type { ProductList } from '@/lib/types';

const PREVIEW_COUNT = 8;

export default async function HomePage() {
  const lists = await Promise.all(
    CATEGORIES.map((c) => productApi<ProductList>(`/api/products?category=${c.code}&sort=latest&page=1`)),
  );
  return (
    <main className="flex flex-col gap-14">
      {CATEGORIES.map((c, i) => (
        <Fragment key={c.code}>
          {i > 0 && <RulerDivider />}
          <section className="flex flex-col gap-6">
            <SectionHeader
              label={c.code}
              title={`${c.name} 신상품`}
              more={{ href: productListHref({ category: c.code }), text: '더 보기' }}
            />
            <ul className="grid grid-cols-4 gap-x-4 gap-y-10">
              {lists[i].items.slice(0, PREVIEW_COUNT).map((p) => (
                <ProductCard key={p.id} product={p} />
              ))}
            </ul>
          </section>
        </Fragment>
      ))}
    </main>
  );
}
