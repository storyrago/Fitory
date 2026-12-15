'use client';

import Link from 'next/link';
import { useEffect, useState, type ReactNode } from 'react';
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
      <Status gauge="processing" message="주문이 완료되었습니다.">
        <Link href={`/mypage/orders/${orderId}`} className={LINK}>
          주문 상세 보기
        </Link>
      </Status>
    );
  }
  if (order?.status === 'FAILED') {
    return (
      <Status gauge="failed" message={failureMessage(order.failureReason)}>
        <Link href="/cart" className={LINK}>
          장바구니로
        </Link>
      </Status>
    );
  }
  if (slow) {
    return (
      <Status gauge="processing" message="처리가 늦어지고 있습니다.">
        <p className="text-small font-bold">
          <Link href="/mypage/orders" className={LINK}>
            주문내역
          </Link>
          에서 확인하세요.
        </p>
      </Status>
    );
  }
  return <Status gauge="processing" message="주문을 처리하고 있습니다." />;
}

const LINK = 'text-small font-bold text-brand underline';

/** 피그마 Order Processing(40:7624)의 줄자 게이지와 문구. 실패하면 게이지가 회색이다(40:7737). */
function Status({ gauge, message, children }: { gauge: 'processing' | 'failed'; message: string; children?: ReactNode }) {
  return (
    <>
      {/* eslint-disable-next-line @next/next/no-img-element -- 고정 크기 SVG */}
      <img src={`/illustrations/gauge-${gauge}.svg`} alt="" width={400} height={72} />
      <div role="status" className="flex flex-col items-center gap-3 text-center">
        <p className="text-title font-bold">{message}</p>
        {children}
      </div>
    </>
  );
}
