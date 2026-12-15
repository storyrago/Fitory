import { materialRows } from '@/lib/material';
import type { ProductDetail } from '@/lib/types';

/** 판매사가 밝힌 소재 정보. 값이 없는 항목은 빠지고, 하나도 없으면 아무것도 그리지 않는다. */
export default function MaterialInfo({ product }: { product: ProductDetail }) {
  const rows = materialRows(product);
  if (rows.length === 0) {
    return null;
  }
  return (
    <section aria-label="소재 정보" className="border-t border-hairline pt-4">
      <dl className="material-list flex flex-col gap-2.5 text-caption">
        {rows.map((row) => (
          <div key={row.label} className="flex gap-6">
            <dt className="w-16 shrink-0 text-subtle">{row.label}</dt>
            <dd className="text-ink">{row.value}</dd>
          </div>
        ))}
      </dl>
    </section>
  );
}
