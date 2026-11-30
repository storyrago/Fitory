import Link from 'next/link';
import ProductCard from '@/components/ProductCard';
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
    <main>
      {CATEGORIES.map((c, i) => (
        <section key={c.code}>
          <div className="section-head">
            <h2>{c.name} 신상품</h2>
            <Link href={productListHref({ category: c.code })}>더 보기</Link>
          </div>
          <ul className="grid">
            {lists[i].items.slice(0, PREVIEW_COUNT).map((p) => (
              <ProductCard key={p.id} product={p} />
            ))}
          </ul>
        </section>
      ))}
    </main>
  );
}
