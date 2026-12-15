'use client';

import { useState } from 'react';
import { checkoutHref } from '@/lib/checkout';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import type { ProductDetail } from '@/lib/types';
import { buttonClass } from '@/components/ui/Button';

export default function AddToCart({ stocks }: { stocks: ProductDetail['stocks'] }) {
  const [variantId, setVariantId] = useState<number | null>(null);
  const [quantity, setQuantity] = useState(1);
  const [message, setMessage] = useState('');

  function selected(): number | null {
    if (variantId === null) {
      setMessage('사이즈를 선택해 주세요.');
    }
    return variantId;
  }

  async function addToCart() {
    const id = selected();
    if (id === null) {
      return;
    }
    const result = await request('POST', '/api/carts/me/items', { variantId: id, quantity });
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    setMessage(result.ok ? '장바구니에 담았습니다.' : result.error.message);
  }

  function buyNow() {
    const id = selected();
    if (id !== null) {
      // 로그인하지 않았으면 주문서 화면이 로그인 화면으로 보내고, 로그인 뒤 다시 주문서로 돌아온다
      window.location.href = checkoutHref([{ variantId: id, quantity }], false);
    }
  }

  return (
    <div className="form">
      <label>
        사이즈
        <select aria-label="사이즈" value={variantId ?? ''} onChange={(e) => setVariantId(e.target.value ? Number(e.target.value) : null)}>
          <option value="">선택</option>
          {stocks.map((s) => (
            <option key={s.variantId} value={s.variantId} disabled={s.status === 'SOLD_OUT'}>
              {s.label}
              {s.status === 'SOLD_OUT' ? ' (품절)' : ''}
            </option>
          ))}
        </select>
      </label>
      <label>
        수량
        <select aria-label="수량" value={quantity} onChange={(e) => setQuantity(Number(e.target.value))}>
          {Array.from({ length: 10 }, (_, i) => i + 1).map((n) => (
            <option key={n} value={n}>
              {n}
            </option>
          ))}
        </select>
      </label>
      <div className="actions">
        <button type="button" className={buttonClass('outline')} onClick={addToCart}>
          장바구니 담기
        </button>
        <button type="button" className={buttonClass('primary')} onClick={buyNow}>
          바로 주문
        </button>
      </div>
      {message && <p role="status">{message}</p>}
    </div>
  );
}
