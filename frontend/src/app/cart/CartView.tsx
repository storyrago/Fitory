'use client';

import { useState } from 'react';
import { checkoutHref } from '@/lib/checkout';
import { redirectToLoginIfExpired, request, type ApiResult } from '@/lib/client-api';
import { won } from '@/lib/format';
import type { Cart, CartLine } from '@/lib/types';
import { buttonClass } from '@/components/ui/Button';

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
    return <p>장바구니가 비어 있습니다.</p>;
  }

  return (
    <>
      <ul className="address-list" aria-label="장바구니">
        {lines.map((l) => (
          <li key={l.id}>
            <label>
              <input
                type="checkbox"
                checked={l.available && checked.has(l.id)}
                disabled={!l.available}
                onChange={() => toggle(l.id)}
              />
              {l.productName ? `${l.brandName} ${l.productName} / ${l.sizeLabel}` : '판매가 끝난 상품'}
            </label>
            {l.stockStatus === 'SOLD_OUT' && <span className="tag">품절</span>}
            {l.lineAmount !== null && <p>{won(l.lineAmount)}</p>}
            <div className="actions">
              <label>
                수량
                <select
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
                </select>
              </label>
              <button
                type="button"
                className={buttonClass('outline')}
                onClick={async () => apply(await request('DELETE', `${BASE}/items/${l.id}`))}
              >
                삭제
              </button>
            </div>
          </li>
        ))}
      </ul>
      {error && <p className="field-error">{error}</p>}
      <button type="button" className={buttonClass('primary')} onClick={order}>
        선택 상품 주문하기
      </button>
    </>
  );
}
