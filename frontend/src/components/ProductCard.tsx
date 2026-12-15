import Link from 'next/link';
import { won } from '@/lib/format';
import type { ProductListItem, ProductSummary, WishState } from '@/lib/types';
import WishButton from './WishButton';

type Props = {
  /** 베스트·이건 어때요?는 brandId, status가 없다 */
  product: ProductSummary & Partial<Pick<ProductListItem, 'brandId' | 'status'>>;
  /** 베스트의 순위 번호 */
  rank?: number;
  /** "★ 4.3 (27)". 후기가 없으면 null */
  rating?: string | null;
  /** 이건 어때요?의 신상품 자리 */
  isNew?: boolean;
  /** 있으면 하트와 찜 수를 보인다 */
  wish?: WishState;
};

const LIME_BADGE = 'rounded-sm bg-lime px-2 py-1 text-micro font-bold text-brand';
const INK_BADGE = 'rounded-sm bg-ink px-2 py-1 text-micro font-bold text-white';

/** 피그마 ProductCard(5:61). e2e가 product-card·name·brand·rank·badge 클래스로 찾는다. */
export default function ProductCard({ product, rank, rating, isNew, wish }: Props) {
  const href = `/products/${product.id}`;
  const stopped = product.status === 'STOPPED';
  const stock = stopped ? '판매 중지' : product.soldOut ? '품절' : null;
  return (
    <li className="product-card flex flex-col">
      <Link
        href={href}
        className="relative block aspect-[228/274] overflow-hidden rounded-md bg-surface"
        tabIndex={-1}
        aria-hidden="true"
      >
        {product.mainImage && <img src={product.mainImage} alt="" className="h-full w-full object-cover" />}
        <span className="absolute top-2.5 left-2.5 flex gap-1">
          {rank !== undefined && <span className={`rank ${LIME_BADGE}`}>{rank}</span>}
          {isNew && <span className={LIME_BADGE}>NEW</span>}
          {stock && <span className={`badge ${INK_BADGE}`}>{stock}</span>}
        </span>
      </Link>
      <p className="brand mt-2.5 text-small font-bold">
        {product.brandId !== undefined ? (
          <Link href={`/brands/${product.brandId}`}>{product.brandName}</Link>
        ) : (
          product.brandName
        )}
      </p>
      <p className="name text-small text-muted">
        <Link href={href}>{product.name}</Link>
      </p>
      <p className="flex items-baseline gap-1 pt-1">
        {product.discountRate > 0 && <span className="text-small font-bold text-brand">{product.discountRate}%</span>}
        <strong className="text-body font-bold">{won(product.salePrice)}</strong>
        {product.discountRate > 0 && <s className="text-small text-subtle">{won(product.listPrice)}</s>}
      </p>
      {(rating || wish) && (
        <div className="mt-1 flex items-center gap-2 text-micro text-subtle">
          {rating && <span>{rating}</span>}
          {wish && <WishButton productId={product.id} wished={wish.wished} wishCount={wish.wishCount} />}
        </div>
      )}
    </li>
  );
}
