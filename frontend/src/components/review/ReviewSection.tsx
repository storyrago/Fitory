'use client';

import { useEffect, useState } from 'react';
import { request } from '@/lib/client-api';
import { appendReviews, RETRY_TEXT, type Review, type ReviewPage } from '@/lib/review';
import ReviewCard from './ReviewCard';
import ReviewSummary from './ReviewSummary';
import { buttonClass } from '@/components/ui/Button';
import { SectionHeader } from '@/components/ui/SectionHeader';

const SECTION = 'flex flex-col gap-5 pt-16 pb-24';
// 피그마 일부 오류(40:10072)의 빈 후기·오류 상자
const EMPTY = 'rounded-2xl bg-surface py-16 text-center text-caption text-muted';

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
    return (
      <section aria-label="후기" className={SECTION}>
        <SectionHeader label="REVIEW" title="후기" />
      </section>
    );
  }
  if (state.kind === 'error') {
    return (
      <section aria-label="후기" className={SECTION}>
        <SectionHeader label="REVIEW" title="후기" />
        <p className={EMPTY}>후기를 불러오지 못했어요. {RETRY_TEXT}</p>
      </section>
    );
  }
  return (
    <section aria-label="후기" className={SECTION}>
      <SectionHeader label="REVIEW" title={`후기 ${state.totalCount}개`} />
      <ReviewSummary productId={productId} />
      {state.items.length === 0 && <p className={EMPTY}>아직 후기가 없어요</p>}
      {state.items.length > 0 && (
        <div className="grid grid-cols-2 gap-x-5">
          {state.items.map((r) => (
            <ReviewCard key={r.id} review={r} />
          ))}
        </div>
      )}
      {state.page < state.totalPages && (
        <p className="flex justify-center">
          <button type="button" className={buttonClass('outline', 'w-60')} onClick={more} disabled={busy}>
            후기 더 보기
          </button>
        </p>
      )}
      {moreError && <p className="form-error text-center text-caption text-danger">{RETRY_TEXT}</p>}
    </section>
  );
}
