'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { request } from '@/lib/client-api';
import { missingLines, POLL_LIMIT, POLL_MS, RETRY_TEXT, reviewAction, type LineReview } from '@/lib/review';
import { buttonClass } from '@/components/ui/Button';

type Props = { orderId: number; lines: { orderLineId: number; label: string }[] };
type State = { kind: 'loading' } | { kind: 'error' } | { kind: 'ok'; statuses: LineReview[]; stale: boolean };

/**
 * 확정된 주문의 줄마다 후기 버튼. 브라우저에서 따로 불러오므로 review가 내려가도 주문 상세는 뜬다.
 * 확정 이벤트가 아직 review에 닿지 않은 줄이 있으면 2초마다 5번까지 다시 묻는다(설계서 7장).
 */
export default function OrderReviews({ orderId, lines }: Props) {
  const [state, setState] = useState<State>({ kind: 'loading' });

  useEffect(() => {
    let stopped = false;
    let timer: ReturnType<typeof setTimeout>;
    let tries = 0;
    const ids = lines.map((l) => l.orderLineId);
    async function load() {
      const result = await request<LineReview[]>('GET', `/api/reviews/orders/${orderId}`);
      if (stopped) {
        return;
      }
      if (!result.ok) {
        setState({ kind: 'error' });
        return;
      }
      tries += 1;
      const waiting = missingLines(ids, result.data).length > 0;
      setState({ kind: 'ok', statuses: result.data, stale: waiting && tries > POLL_LIMIT });
      if (waiting && tries <= POLL_LIMIT) {
        timer = setTimeout(load, POLL_MS);
      }
    }
    load();
    return () => {
      stopped = true;
      clearTimeout(timer);
    };
  }, [orderId, lines]);

  if (state.kind === 'loading') {
    return null;
  }
  if (state.kind === 'error') {
    return <p className="text-small text-muted">후기 버튼을 불러오지 못했어요. {RETRY_TEXT}</p>;
  }
  return (
    <ul className="border-t border-hairline" aria-label="후기">
      {lines.map((l) => {
        const action = reviewAction(l.orderLineId, state.statuses);
        return (
          <li key={l.orderLineId} className="flex items-center justify-between gap-6 border-b border-hairline py-4">
            {l.label}
            <div className="flex shrink-0 items-center gap-3">
              {action.kind === 'write' && (
                <Link className={buttonClass('outline', 'w-[120px]')} href={`/mypage/reviews/new?orderId=${orderId}&lineId=${l.orderLineId}`}>
                  후기 쓰기
                </Link>
              )}
              {action.kind === 'edit' && (
                <Link className={buttonClass('outline', 'w-[120px]')} href={`/mypage/reviews/${action.reviewId}/edit`}>
                  후기 수정
                </Link>
              )}
              {action.kind === 'pending' && (
                <>
                  <button type="button" className={buttonClass('outline', 'w-[120px]')} disabled>
                    후기 쓰기
                  </button>
                  <span className="order-first text-small text-muted">{state.stale ? '새로고침해 주세요' : '잠시 후 쓸 수 있어요'}</span>
                </>
              )}
            </div>
          </li>
        );
      })}
    </ul>
  );
}
