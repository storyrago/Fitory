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
    <section aria-labelledby="fitory-analysis-heading" className="fitory-analysis">
      <h2 id="fitory-analysis-heading">Fitory 분석</h2>
      {state.kind === 'error' && <p className="muted">{INSIGHT_ERROR_TEXT}</p>}
      {state.kind === 'ok' && (
        <>
          {state.insight.evaluated && (
            <section aria-labelledby="discount-reasons-heading">
              <h3 id="discount-reasons-heading">{INSIGHT_TITLE}</h3>
              {state.insight.reasons.length === 0 ? (
                <p>{NO_REASON_TEXT}</p>
              ) : (
                <ul className="reason-list">
                  {state.insight.reasons.map((reason) => {
                    const view = reasonView(reason);
                    return (
                      <li key={reason.kind}>
                        <strong>{view.title}</strong>
                        <p>{view.detail}</p>
                      </li>
                    );
                  })}
                </ul>
              )}
              <p className="muted">{INSIGHT_NOTICE}</p>
            </section>
          )}
          <PriceHistoryChart history={state.insight.priceHistory} />
        </>
      )}
    </section>
  );
}
