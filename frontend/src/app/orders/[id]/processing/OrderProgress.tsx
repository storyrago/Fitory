'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { request } from '@/lib/client-api';
import { failureMessage } from '@/lib/order-status';
import type { OrderDetail } from '@/lib/types';

const POLL_MS = 1000;
const SLOW_MS = 30_000;

export default function OrderProgress({ orderId }: { orderId: number }) {
  const [order, setOrder] = useState<OrderDetail | null>(null);
  const [slow, setSlow] = useState(false);

  useEffect(() => {
    const startedAt = Date.now();
    let stopped = false;
    async function poll() {
      const result = await request<OrderDetail>('GET', `/api/orders/${orderId}`);
      if (stopped) {
        return;
      }
      if (result.ok) {
        setOrder(result.data);
        if (result.data.status !== 'PROCESSING') {
          return;
        }
      }
      if (Date.now() - startedAt >= SLOW_MS) {
        setSlow(true);
        return;
      }
      setTimeout(poll, POLL_MS);
    }
    poll();
    return () => {
      stopped = true;
    };
  }, [orderId]);

  if (order?.status === 'CONFIRMED') {
    return (
      <p role="status">
        주문이 완료되었습니다. <Link href={`/mypage/orders/${orderId}`}>주문 상세 보기</Link>
      </p>
    );
  }
  if (order?.status === 'FAILED') {
    return (
      <p role="status">
        {failureMessage(order.failureReason)} <Link href="/cart">장바구니로</Link>
      </p>
    );
  }
  if (slow) {
    return (
      <p role="status">
        처리가 늦어지고 있습니다. <Link href="/mypage/orders">주문내역</Link>에서 확인하세요.
      </p>
    );
  }
  return <p role="status">주문을 처리하고 있습니다.</p>;
}
