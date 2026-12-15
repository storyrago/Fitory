'use client';

import { useState } from 'react';
import { checkoutHref } from '@/lib/checkout';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import type { ProductDetail } from '@/lib/types';
import { buttonClass } from '@/components/ui/Button';

const SELECT =
  'h-[52px] w-full cursor-pointer rounded-md border border-hairline bg-white px-4 text-body focus:border-brand focus:outline-none';

/** 사이즈·수량 고르기와 피그마 Actions(8:495) 줄. wish 자리에 찜 버튼을 받아 버튼 앞에 둔다. */
export default function AddToCart({ stocks, wish }: { stocks: ProductDetail['stocks']; wish?: React.ReactNode }) {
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
    <div className="flex flex-col gap-4 pt-5 pb-4">
      <div className="flex gap-2">
        <label className="flex flex-1 flex-col gap-2 text-small font-bold">
          사이즈
          <select
            aria-label="사이즈"
            className={SELECT}
            value={variantId ?? ''}
            onChange={(e) => setVariantId(e.target.value ? Number(e.target.value) : null)}
          >
            <option value="">선택</option>
            {stocks.map((s) => (
              <option key={s.variantId} value={s.variantId} disabled={s.status === 'SOLD_OUT'}>
                {s.label}
                {s.status === 'SOLD_OUT' ? ' (품절)' : ''}
              </option>
            ))}
          </select>
        </label>
        <label className="flex w-32 flex-col gap-2 text-small font-bold">
          수량
          <select aria-label="수량" className={SELECT} value={quantity} onChange={(e) => setQuantity(Number(e.target.value))}>
            {Array.from({ length: 10 }, (_, i) => i + 1).map((n) => (
              <option key={n} value={n}>
                {n}
              </option>
            ))}
          </select>
        </label>
      </div>
      <div className="flex gap-2">
        {wish}
        <button type="button" className={buttonClass('outline', 'h-14 flex-1')} onClick={addToCart}>
          장바구니 담기
        </button>
        <button type="button" className={buttonClass('primary', 'h-14 flex-1')} onClick={buyNow}>
          바로 주문
        </button>
      </div>
      {message && (
        <p role="status" className="text-small text-brand">
          {message}
        </p>
      )}
    </div>
  );
}
