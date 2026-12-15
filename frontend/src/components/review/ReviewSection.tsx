'use client';

import { useEffect, useState } from 'react';
import { request } from '@/lib/client-api';
import { appendReviews, RETRY_TEXT, type Review, type ReviewPage } from '@/lib/review';
import ReviewCard from './ReviewCard';
import ReviewSummary from './ReviewSummary';
import { buttonClass } from '@/components/ui/Button';

type State =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'ok'; items: Review[]; totalCount: number; page: number; totalPages: number };

/**
 * 상품 상세 아래의 후기. 브라우저에서 따로 불러오므로 review가 내려가도 상품 화면은 뜬다.
 * 10개씩 보여 주고 [후기 더 보기]로 다음 10개를 이어 붙인다.
 */
export default function ReviewSection({ productId }: { productId: number }) {
  const [state, setState] = useState<State>({ kind: 'loading' });
  const [moreError, setMoreError] = useState(false);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    let stopped = false;
    request<ReviewPage>('GET', `/api/reviews?productId=${productId}&page=1`).then((result) => {
      if (stopped) {
        return;
      }
      setState(result.ok ? { kind: 'ok', ...result.data } : { kind: 'error' });
    });
    return () => {
      stopped = true;
    };
  }, [productId]);

  async function more() {
    if (state.kind !== 'ok') {
      return;
    }
    setBusy(true);
    const result = await request<ReviewPage>('GET', `/api/reviews?productId=${productId}&page=${state.page + 1}`);
    setBusy(false);
    if (!result.ok) {
      setMoreError(true);
      return;
    }
    setMoreError(false);
    setState({ ...state, ...result.data, items: appendReviews(state.items, result.data.items) });
  }

  if (state.kind === 'loading') {
    return <h2>후기</h2>;
  }
  if (state.kind === 'error') {
    return (
      <section aria-label="후기">
        <h2>후기</h2>
        <p className="muted">후기를 불러오지 못했어요. {RETRY_TEXT}</p>
      </section>
    );
  }
  return (
    <section aria-label="후기">
      <h2>후기 {state.totalCount}개</h2>
      <ReviewSummary productId={productId} />
      {state.items.length === 0 && <p>아직 후기가 없어요</p>}
      {state.items.map((r) => (
        <ReviewCard key={r.id} review={r} />
      ))}
      {state.page < state.totalPages && (
        <p>
          <button type="button" className={buttonClass('outline')} onClick={more} disabled={busy}>
            후기 더 보기
          </button>
        </p>
      )}
      {moreError && <p className="form-error">{RETRY_TEXT}</p>}
    </section>
  );
}
