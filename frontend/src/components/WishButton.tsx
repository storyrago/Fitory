'use client';

import { useState } from 'react';
import { request } from '@/lib/client-api';
import type { WishState } from '@/lib/types';
import { loginHref, wishText } from '@/lib/wish';

type Props = {
  productId: number;
  wished: boolean;
  wishCount: number;
  /** box: 상품 상세의 56px 상자(피그마 8:496). 하트 아이콘 위, 찜 수 아래 */
  variant?: 'inline' | 'box';
};

/** 하트와 찜 수. 로그인하지 않았으면 로그인 화면으로 보내고, 로그인하면 지금 화면으로 돌아온다. */
export default function WishButton({ productId, wished, wishCount, variant = 'inline' }: Props) {
  const [state, setState] = useState<WishState>({ wished, wishCount });
  const [busy, setBusy] = useState(false);

  async function toggle() {
    setBusy(true);
    const result = await request<WishState>(state.wished ? 'DELETE' : 'PUT', `/api/products/${productId}/wish`);
    setBusy(false);
    if (result.ok) {
      setState(result.data);
      return;
    }
    if (result.status === 401) {
      window.location.href = loginHref(window.location.pathname + window.location.search);
      return;
    }
    window.alert(result.error.message);
  }

  if (variant === 'box') {
    return (
      <button
        type="button"
        className="wish flex size-14 shrink-0 cursor-pointer flex-col items-center justify-center rounded-[10px] border border-hairline text-micro text-muted disabled:opacity-40"
        aria-label="찜"
        aria-pressed={state.wished}
        disabled={busy}
        onClick={toggle}
      >
        {/* eslint-disable-next-line @next/next/no-img-element -- 피그마 아이콘(icon/heart, icon/heart-filled) */}
        <img src={state.wished ? '/icons/heart-filled.svg' : '/icons/heart.svg'} alt="" width={20} height={20} />
        {state.wishCount.toLocaleString('ko-KR')}
      </button>
    );
  }

  return (
    <button
      type="button"
      className={`wish cursor-pointer disabled:opacity-40 ${state.wished ? 'text-brand' : ''}`}
      aria-label="찜"
      aria-pressed={state.wished}
      disabled={busy}
      onClick={toggle}
    >
      {wishText(state.wished, state.wishCount)}
    </button>
  );
}
