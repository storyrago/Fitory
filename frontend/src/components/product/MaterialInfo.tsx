import { materialRows } from '@/lib/material';
import type { ProductDetail } from '@/lib/types';

/** 판매사가 밝힌 소재 정보. 값이 없는 항목은 빠지고, 하나도 없으면 아무것도 그리지 않는다. */
export default function MaterialInfo({ product }: { product: ProductDetail }) {
  const rows = materialRows(product);
  if (rows.length === 0) {
    return null;
  }
  return (
    <section aria-labelledby="material-heading">
      <h2 id="material-heading">소재 정보</h2>
      <dl className="material-list">
        {rows.map((row) => (
          <div key={row.label}>
            <dt>{row.label}</dt>
            <dd>{row.value}</dd>
          </div>
        ))}
      </dl>
    </section>
  );
}
