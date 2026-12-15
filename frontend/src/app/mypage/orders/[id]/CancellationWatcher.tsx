'use client';

import { useRouter } from 'next/navigation';
import { useEffect, useState } from 'react';
import { hasProcessingCancellation } from '@/lib/cancel';
import { request } from '@/lib/client-api';
import type { OrderDetail } from '@/lib/types';

const POLL_MS = 2000;
const SLOW_MS = 30_000;

/** 승인된 취소가 끝날 때까지 2초마다 확인하고, 끝나면 화면을 새로 그린다. 30초가 지나면 멈춘다. */
export default function CancellationWatcher({ orderId }: { orderId: number }) {
  const router = useRouter();
  const [slow, setSlow] = useState(false);

  useEffect(() => {
    const startedAt = Date.now();
    let stopped = false;
    let timer: ReturnType<typeof setTimeout>;
    async function poll() {
      const result = await request<OrderDetail>('GET', `/api/orders/${orderId}`);
      if (stopped) {
        return;
      }
      if (result.ok && !hasProcessingCancellation(result.data.cancellations)) {
        router.refresh();
        return;
      }
      if (Date.now() - startedAt >= SLOW_MS) {
        setSlow(true);
        return;
      }
      timer = setTimeout(poll, POLL_MS);
    }
    timer = setTimeout(poll, POLL_MS);
    return () => {
      stopped = true;
      clearTimeout(timer);
    };
  }, [orderId, router]);

  return <p role="status" className="text-small text-muted">{slow ? '처리가 늦어지고 있습니다. 잠시 후 다시 확인해 주세요.' : '취소를 처리하고 있습니다.'}</p>;
}
