'use client';

import { useEffect } from 'react';
import { request } from '@/lib/client-api';

/**
 * 로그인한 회원이 상품 상세를 열면 조회 기록을 보낸다. 실패해도 화면은 아무것도 하지 않는다(설계서 8장).
 * 같은 날 두 번째부터는 ranking이 무시하므로 다시 보내도 된다.
 */
export default function ViewRecorder({ productId }: { productId: number }) {
  useEffect(() => {
    void request('POST', '/api/rankings/views', { productId });
  }, [productId]);
  return null;
}
