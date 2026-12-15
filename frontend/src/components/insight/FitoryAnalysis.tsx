'use client';

import { useEffect, useState } from 'react';
import { request } from '@/lib/client-api';
import {
  INSIGHT_ERROR_TEXT,
  INSIGHT_NOTICE,
  INSIGHT_TITLE,
  NO_REASON_TEXT,
  reasonView,
  type PriceInsight,
} from '@/lib/insight';
import { SectionHeader } from '@/components/ui/SectionHeader';
import PriceHistoryChart from './PriceHistoryChart';

type State = { kind: 'loading' } | { kind: 'error' } | { kind: 'ok'; insight: PriceInsight };

/**
 * 상세 설명 아래, 후기 바로 위의 Fitory 분석. 판매사가 쓴 내용이 아니라 Fitory가 가격·재고·판매 기록으로 추정한 것이라
 * 판매사 정보와 나눠 둔다. 브라우저에서 따로 불러오므로 계산이 늦거나 실패해도 상품 화면은 뜬다.
 */
export default function FitoryAnalysis({ productId }: { productId: number }) {
  const [state, setState] = useState<State>({ kind: 'loading' });

  useEffect(() => {
    let stopped = false;
    request<PriceInsight>('GET', `/api/products/${productId}/price-insight`).then((result) => {
      if (!stopped) {
        setState(result.ok ? { kind: 'ok', insight: result.data } : { kind: 'error' });
      }
    });
    return () => {
      stopped = true;
    };
  }, [productId]);

  return (
    <section aria-label="Fitory 분석" className="fitory-analysis flex flex-col gap-5 py-16">
      <SectionHeader label="INSIGHT" title="Fitory 분석" />
      {state.kind === 'error' && (
        <p className="flex h-[279px] items-center justify-center rounded-2xl bg-surface text-caption text-muted">
          {INSIGHT_ERROR_TEXT}
        </p>
      )}
      {state.kind === 'ok' && (
        <div className="flex items-start gap-5">
          <div className="flex min-w-0 flex-1 self-stretch rounded-2xl bg-surface px-7 py-6">
            <PriceHistoryChart history={state.insight.priceHistory} />
          </div>
          {state.insight.evaluated && (
            <section
              aria-labelledby="discount-reasons-heading"
              className="flex min-w-0 flex-1 flex-col gap-3.5 rounded-2xl border border-hairline px-7 py-6"
            >
              <h3 id="discount-reasons-heading" className="text-small font-bold">
                {INSIGHT_TITLE}
              </h3>
              {state.insight.reasons.length === 0 ? (
                <p className="text-caption text-muted">{NO_REASON_TEXT}</p>
              ) : (
                <ul className="reason-list flex flex-col gap-3.5">
                  {state.insight.reasons.map((reason) => {
                    const view = reasonView(reason);
                    return (
                      <li key={reason.kind} className="flex flex-col gap-0.5">
                        <strong className="text-small font-bold">{view.title}</strong>
                        <p className="text-caption text-muted">{view.detail}</p>
                      </li>
                    );
                  })}
                </ul>
              )}
              <p className="text-micro text-subtle">{INSIGHT_NOTICE}</p>
            </section>
          )}
        </div>
      )}
    </section>
  );
}
