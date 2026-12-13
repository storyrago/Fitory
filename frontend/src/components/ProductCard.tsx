import Link from 'next/link';
import { won } from '@/lib/format';
import type { ProductSummary } from '@/lib/types';

type Props = {
  product: ProductSummary;
  /** 베스트의 순위 번호 */
  rank?: number;
  /** "★ 4.3 (27)". 후기가 없으면 null */
  rating?: string | null;
  /** 이건 어때요?의 신상품 자리 */
  isNew?: boolean;
};

export default function ProductCard({ product, rank, rating, isNew }: Props) {
  return (
    <li className="product-card">
      <Link href={`/products/${product.id}`}>
        <div className="thumb">
          {product.mainImage && <img src={product.mainImage} alt="" />}
          {product.soldOut && <span className="badge">품절</span>}
          {rank !== undefined && <span className="rank">{rank}</span>}
        </div>
        <p className="brand">{product.brandName}</p>
        <p className="name">{product.name}</p>
        <p className="price">
          {product.discountRate > 0 && <span className="rate">{product.discountRate}%</span>}
          <strong>{won(product.salePrice)}</strong>
          {product.discountRate > 0 && <s>{won(product.listPrice)}</s>}
        </p>
        {isNew && <p className="new-label">새로 나왔어요</p>}
        {rating && <p className="rating">{rating}</p>}
      </Link>
    </li>
  );
}
