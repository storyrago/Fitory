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
import { RulerDivider } from '@/components/ui/RulerDivider';
import { SectionHeader } from '@/components/ui/SectionHeader';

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

  const wish = (
    <div className="flex size-14 shrink-0 items-center justify-center rounded-[10px] border border-hairline text-micro text-muted">
      <WishButton productId={product.id} wished={product.wished} wishCount={product.wishCount} />
    </div>
  );

  return (
    <main>
      {loggedIn && <ViewRecorder productId={product.id} />}
      <div className="flex items-start pb-16">
        <div className="flex w-[600px] shrink-0 flex-col gap-3 border-r border-hairline pr-10">
          <div className="h-[672px] w-[560px] overflow-hidden rounded-md bg-surface">
            {mainImage && <img className="h-full w-full object-cover" src={mainImage.path} alt={product.name} />}
          </div>
          {subImages.length > 0 && (
            <div className="flex gap-2">
              {subImages.map((i) => (
                <img key={i.path} src={i.path} alt="" className="h-[77px] w-16 rounded-sm bg-surface object-cover" />
              ))}
            </div>
          )}
        </div>

        <div className="flex min-w-0 flex-1 flex-col pl-10">
          <div className="flex flex-col gap-1.5 pb-5">
            <p className="brand text-body font-bold underline">
              <Link href={`/brands/${product.brand.id}`}>{product.brand.name}</Link>
            </p>
            <h1 className="text-title">{product.name}</h1>
            <p className="text-caption text-subtle">
              {product.categoryName} · {product.subTypeName} · <span>핏: {product.fitName}</span>
            </p>
          </div>

          <div className="flex flex-col gap-1 pb-5">
            <p className="text-caption text-subtle">판매가</p>
            <p className="sale flex items-baseline gap-2">
              {product.discountRate > 0 && (
                <span className="rate text-[26px] font-bold tracking-[-0.3px] text-brand">{product.discountRate}%</span>
              )}
              <strong className="text-display font-bold">{won(product.salePrice)}</strong>
              {product.discountRate > 0 && <s className="text-small text-subtle">{won(product.listPrice)}</s>}
            </p>
          </div>

          {product.status === 'STOPPED' && (
            <p className="stopped mb-5 rounded-md bg-surface px-4 py-3 text-small font-bold">현재 판매하지 않는 상품입니다</p>
          )}

          <div className="flex flex-col gap-3 border-t border-hairline py-5">
            <h2 id="stock-heading" className="text-small font-bold">
              사이즈별 재고
            </h2>
            <ul className="stock-list flex flex-wrap gap-2" aria-labelledby="stock-heading">
              {product.stocks.map((s) => (
                <li
                  key={s.variantId}
                  className={[
                    'flex h-[60px] w-[98px] flex-col items-center justify-center gap-0.5 rounded-full border border-hairline',
                    s.status === 'SOLD_OUT' ? 'sold-out text-subtle' : '',
                  ].join(' ')}
                >
                  <span className={`text-small ${s.status === 'SOLD_OUT' ? '' : 'text-ink'}`}>{s.label}</span>{' '}
                  <span className={`text-micro ${s.status === 'SOLD_OUT' ? '' : 'text-muted'}`}>{stockText(s)}</span>
                </li>
              ))}
            </ul>
          </div>

          <SizeRecommendation
            productId={product.id}
            category={product.category}
            subType={product.subType}
            sizeChart={product.sizeChart}
          />

          {product.status === 'ON_SALE' && product.stocks.some((s) => s.status !== 'SOLD_OUT') ? (
            <AddToCart stocks={product.stocks} wish={wish} />
          ) : (
            <div className="pt-5 pb-4">{wish}</div>
          )}
          <MaterialInfo product={product} />
        </div>
      </div>

      <section aria-label="사이즈별 실측표" className="flex flex-col gap-3 pb-16">
        <SectionHeader label="SIZE" title="사이즈별 실측표" subtitle="단위: cm" />
        <table className="w-full table-fixed border-t-2 border-brand text-center text-small">
          <caption className="sr-only">사이즈별 실측표</caption>
          <thead>
            <tr className="border-b border-hairline">
              <th scope="col" className="py-3.5 font-bold text-muted">
                사이즈
              </th>
              {items.map((item) => (
                <th key={item.code} scope="col" className="py-3.5 font-bold text-muted">
                  {item.name}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {sizes.map((size) => (
              <tr key={size.variantId} className="border-b border-hairline">
                <td className="py-3.5 font-bold">{size.label}</td>
                {items.map((item) => (
                  <td key={item.code} className="py-3.5">
                    {size.values[item.code] === undefined ? '-' : size.values[item.code].toFixed(1)}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </section>

      <FullRuler />
      <section className="flex flex-col gap-5 py-16">
        <SectionHeader label="DETAIL" title="상세 설명" />
        <p className="text-body whitespace-pre-line">{product.description}</p>
        {detailImages.length > 0 && (
          <div className="flex flex-col items-center">
            {detailImages.map((i) => (
              <img key={i.path} src={i.path} alt="" className="max-w-full" />
            ))}
          </div>
        )}
      </section>
      <FullRuler />
      <FitoryAnalysis productId={product.id} />
      <FullRuler />
      <ReviewSection productId={product.id} />
    </main>
  );
}

/** 피그마처럼 섹션 사이 줄자 구분선은 화면 폭(1440) 전체에 긋는다. */
function FullRuler() {
  return (
    <div className="-mx-[120px] w-[1440px]">
      <RulerDivider />
    </div>
  );
}
