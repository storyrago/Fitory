import { cookies } from 'next/headers';
import Link from 'next/link';
import { notFound } from 'next/navigation';
import { won } from '@/lib/format';
import { ApiError, productApi } from '@/lib/server-api';
import type { ProductDetail } from '@/lib/types';
import AddToCart from '@/components/AddToCart';
import SizeRecommendation from '@/components/size/SizeRecommendation';
import MaterialInfo from '@/components/product/MaterialInfo';
import ReviewSection from '@/components/review/ReviewSection';
import FitoryAnalysis from '@/components/insight/FitoryAnalysis';
import ViewRecorder from '@/components/ranking/ViewRecorder';
import WishButton from '@/components/WishButton';

function stockText(stock: ProductDetail['stocks'][number]): string {
  if (stock.status === 'SOLD_OUT') {
    return '품절';
  }
  return stock.status === 'LOW' ? `${stock.remaining}개 남음` : '구매 가능';
}

export default async function ProductPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,18}$/.test(id)) {
    notFound();
  }
  let product: ProductDetail;
  try {
    product = await productApi<ProductDetail>(`/api/products/${id}`);
  } catch (e) {
    if (e instanceof ApiError && e.status === 404) {
      notFound();
    }
    throw e;
  }

  // 로그인 쿠키가 있을 때만 조회 기록을 보낸다. 만료된 토큰이면 ranking이 401로 거절하고 화면은 무시한다
  const loggedIn = (await cookies()).has('access_token');
  const mainImage = product.images.find((i) => i.type === 'MAIN');
  const subImages = product.images.filter((i) => i.type === 'SUB');
  const detailImages = product.images.filter((i) => i.type === 'DETAIL');
  const { items, sizes } = product.sizeChart;

  return (
    <main>
      {loggedIn && <ViewRecorder productId={product.id} />}
      <div className="detail">
        <div>
          {mainImage && <img className="main-image" src={mainImage.path} alt={product.name} />}
          <div className="sub-images">
            {subImages.map((i) => (
              <img key={i.path} src={i.path} alt="" />
            ))}
          </div>
        </div>

        <div>
          <p className="brand">
            <Link href={`/brands/${product.brand.id}`}>{product.brand.name}</Link>
          </p>
          <h1>{product.name}</h1>
          <WishButton productId={product.id} wished={product.wished} wishCount={product.wishCount} />
          <p>
            {product.categoryName} / {product.subTypeName}
          </p>
          <p>핏: {product.fitName}</p>
          {product.discountRate > 0 && (
            <p>
              <s>{won(product.listPrice)}</s> <span className="rate">{product.discountRate}%</span>
            </p>
          )}
          <p className="sale">
            <strong>{won(product.salePrice)}</strong>
          </p>

          {product.status === 'STOPPED' && <p className="stopped">현재 판매하지 않는 상품입니다</p>}

          <h2 id="stock-heading">사이즈별 재고</h2>
          <ul className="stock-list" aria-labelledby="stock-heading">
            {product.stocks.map((s) => (
              <li key={s.variantId} className={s.status === 'SOLD_OUT' ? 'sold-out' : undefined}>
                {s.label} {stockText(s)}
              </li>
            ))}
          </ul>
          {product.status === 'ON_SALE' && product.stocks.some((s) => s.status !== 'SOLD_OUT') && (
            <AddToCart stocks={product.stocks} />
          )}
          <SizeRecommendation productId={product.id} category={product.category} subType={product.subType} sizeChart={product.sizeChart} />
          <MaterialInfo product={product} />
        </div>
      </div>

      <table>
        <caption>사이즈별 실측표</caption>
        <thead>
          <tr>
            <th scope="col">사이즈</th>
            {items.map((item) => (
              <th key={item.code} scope="col">
                {item.name}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {sizes.map((size) => (
            <tr key={size.variantId}>
              <td>{size.label}</td>
              {items.map((item) => (
                <td key={item.code}>{size.values[item.code] === undefined ? '-' : size.values[item.code].toFixed(1)}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
      <p>단위: cm</p>

      <h2>상세 설명</h2>
      <p>{product.description}</p>
      <div className="detail-images">
        {detailImages.map((i) => (
          <img key={i.path} src={i.path} alt="" />
        ))}
      </div>
      <FitoryAnalysis productId={product.id} />
      <ReviewSection productId={product.id} />
    </main>
  );
}
