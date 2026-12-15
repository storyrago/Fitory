'use client';

import { useState } from 'react';
import { checkoutHref } from '@/lib/checkout';
import { redirectToLoginIfExpired, request, type ApiResult } from '@/lib/client-api';
import { won } from '@/lib/format';
import type { Cart, CartLine } from '@/lib/types';
import { buttonClass } from '@/components/ui/Button';
import { EmptyState } from '@/components/ui/EmptyState';
import { SelectBox } from '@/components/purchase/SelectBox';
import { SoldOutBadge } from '@/components/purchase/StockBadge';

const BASE = '/api/carts/me';

export default function CartView({ initial }: { initial: CartLine[] }) {
  const [lines, setLines] = useState(initial);
  const [checked, setChecked] = useState<Set<number>>(new Set(initial.filter((l) => l.available).map((l) => l.id)));
  const [error, setError] = useState('');

  /** 변경 결과를 처리하고 목록을 다시 읽는다. */
  async function apply(result: ApiResult<unknown>) {
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    setError(result.ok ? '' : result.error.message);
    const reloaded = await request<Cart>('GET', BASE);
    if (reloaded.ok) {
      setLines(reloaded.data.items);
    }
  }

  function toggle(id: number) {
    setChecked((prev) => {
      const next = new Set(prev);
      if (next.has(id)) {
        next.delete(id);
      } else {
        next.add(id);
      }
      return next;
    });
  }

  function order() {
    const items = lines
      .filter((l) => l.available && checked.has(l.id))
      .map((l) => ({ variantId: l.variantId, quantity: l.quantity }));
    if (items.length === 0) {
      setError('주문할 상품을 선택해 주세요.');
      return;
    }
    window.location.href = checkoutHref(items, true);
  }

  if (lines.length === 0) {
    return <EmptyState illustration="hanger" message="장바구니가 비어 있습니다." />;
  }

  return (
    <div className="flex flex-col items-end gap-8 pb-20">
      <ul className="w-full" aria-label="장바구니">
        {lines.map((l) => (
          <li key={l.id} className="flex items-center gap-4 border-b border-hairline py-6">
            <label className="flex min-w-0 flex-1 cursor-pointer items-center gap-4 has-disabled:cursor-default">
              <span className="relative inline-flex size-5 shrink-0">
                <input
                  type="checkbox"
                  className="peer size-5 cursor-pointer appearance-none rounded-sm border border-hairline bg-white checked:border-ink checked:bg-ink focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand disabled:cursor-default disabled:bg-surface"
                  checked={l.available && checked.has(l.id)}
                  disabled={!l.available}
                  onChange={() => toggle(l.id)}
                />
                {/* eslint-disable-next-line @next/next/no-img-element -- 고정 크기 아이콘 */}
                <img
                  src="/icons/check.svg"
                  alt=""
                  width={20}
                  height={20}
                  className="pointer-events-none absolute inset-0 hidden peer-checked:block"
                />
              </span>
              <span className={l.available ? 'text-ink' : 'text-subtle'}>
                {l.productName ? `${l.brandName} ${l.productName} / ${l.sizeLabel}` : '판매가 끝난 상품'}
              </span>
            </label>
            {l.stockStatus === 'SOLD_OUT' && <SoldOutBadge />}
            {l.lineAmount !== null && <p className="font-bold">{won(l.lineAmount)}</p>}
            <div className="flex items-center gap-2">
              <label className="flex items-center gap-2 text-small text-muted">
                수량
                <SelectBox
                  size="sm"
                  value={l.quantity}
                  onChange={async (e) =>
                    apply(await request('PATCH', `${BASE}/items/${l.id}`, { quantity: Number(e.target.value) }))
                  }
                >
                  {Array.from({ length: 10 }, (_, i) => i + 1).map((n) => (
                    <option key={n} value={n}>
                      {n}
                    </option>
                  ))}
                </SelectBox>
              </label>
              <button
                type="button"
                className={buttonClass('outline', 'h-9! w-[72px]')}
                onClick={async () => apply(await request('DELETE', `${BASE}/items/${l.id}`))}
              >
                삭제
              </button>
            </div>
          </li>
        ))}
      </ul>
      {error && <p className="text-small text-danger">{error}</p>}
      <button type="button" className={buttonClass('primary', 'h-14! w-[280px]')} onClick={order}>
        선택 상품 주문하기
      </button>
    </div>
  );
}
