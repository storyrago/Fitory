import Link from 'next/link';
import { won } from '@/lib/format';
import type { ProductSummary } from '@/lib/types';

export default function ProductCard({ product }: { product: ProductSummary }) {
  return (
    <li className="product-card">
      <Link href={`/products/${product.id}`}>
        <div className="thumb">
          {product.mainImage && <img src={product.mainImage} alt="" />}
          {product.soldOut && <span className="badge">품절</span>}
        </div>
        <p className="brand">{product.brandName}</p>
        <p className="name">{product.name}</p>
        <p className="price">
          {product.discountRate > 0 && <span className="rate">{product.discountRate}%</span>}
          <strong>{won(product.salePrice)}</strong>
          {product.discountRate > 0 && <s>{won(product.listPrice)}</s>}
        </p>
      </Link>
    </li>
  );
}
