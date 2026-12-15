'use client';

import { useState } from 'react';
import { request } from '@/lib/client-api';
import type { WishState } from '@/lib/types';
import { loginHref, wishText } from '@/lib/wish';

type Props = { productId: number; wished: boolean; wishCount: number };

/** 하트와 찜 수. 로그인하지 않았으면 로그인 화면으로 보내고, 로그인하면 지금 화면으로 돌아온다. */
export default function WishButton({ productId, wished, wishCount }: Props) {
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
