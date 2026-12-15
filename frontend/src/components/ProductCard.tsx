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

export default function ProductCard({ product, rank, rating, isNew, wish }: Props) {
  const href = `/products/${product.id}`;
  const stopped = product.status === 'STOPPED';
  return (
    <li className="product-card">
      <Link href={href} className="thumb" tabIndex={-1} aria-hidden="true">
        {product.mainImage && <img src={product.mainImage} alt="" />}
        {stopped ? <span className="badge">판매 중지</span> : product.soldOut && <span className="badge">품절</span>}
        {rank !== undefined && <span className="rank">{rank}</span>}
      </Link>
      <p className="brand">
        {product.brandId !== undefined ? (
          <Link href={`/brands/${product.brandId}`}>{product.brandName}</Link>
        ) : (
          product.brandName
        )}
      </p>
      <p className="name">
        <Link href={href}>{product.name}</Link>
      </p>
      <p className="price">
        {product.discountRate > 0 && <span className="rate">{product.discountRate}%</span>}
        <strong>{won(product.salePrice)}</strong>
        {product.discountRate > 0 && <s>{won(product.listPrice)}</s>}
      </p>
      {isNew && <p className="new-label">새로 나왔어요</p>}
      {rating && <p className="rating">{rating}</p>}
      {wish && <WishButton productId={product.id} wished={wish.wished} wishCount={wish.wishCount} />}
    </li>
  );
}
