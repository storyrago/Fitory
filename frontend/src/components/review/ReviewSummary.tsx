'use client';

import { useEffect, useState } from 'react';
import { request } from '@/lib/client-api';
import { fitSummary, summaryHeadline, type ReviewSummary as Summary } from '@/lib/review';

/** 후기 목록 위의 요약. 불러오지 못했거나 후기가 없으면 그리지 않는다(목록이 따로 안내한다). */
export default function ReviewSummary({ productId }: { productId: number }) {
  const [summary, setSummary] = useState<Summary | null>(null);

  useEffect(() => {
    let stopped = false;
    request<Summary>('GET', `/api/reviews/summary?productId=${productId}`).then((result) => {
      if (!stopped && result.ok) {
        setSummary(result.data);
      }
    });
    return () => {
      stopped = true;
    };
  }, [productId]);

  const headline = summary ? summaryHeadline(summary) : null;
  if (!summary || !headline) {
    return null;
  }
  const fit = fitSummary(summary.fit);
  const { total } = summary.fit;
  // 피그마 Fit bars(9:567). 숫자는 아래 문장이 읽어 주므로 막대는 장식으로 둔다
  const bars = [
    { label: '잘 맞음', n: summary.fit.good },
    { label: '작음', n: summary.fit.tight },
    { label: '큼', n: summary.fit.loose },
  ];
  return (
    <div className="review-summary flex items-center gap-12 rounded-2xl bg-surface px-7 py-6">
      <p className="text-display font-bold">{headline}</p>
      {fit && (
        <div className="flex flex-col gap-2">
          <div aria-hidden="true" className="flex flex-col gap-2">
            {bars.map((b) => {
              const pct = Math.round((b.n * 100) / total);
              return (
                <div key={b.label} className="flex items-center gap-3 text-caption">
                  <span className="w-14 text-muted">{b.label}</span>
                  <span className="relative h-1.5 w-[360px] overflow-hidden rounded-[3px] bg-hairline">
                    <span className="absolute inset-y-0 left-0 rounded-[3px] bg-ink" style={{ width: `${pct}%` }} />
                  </span>
                  <span>{pct}%</span>
                </div>
              );
            })}
          </div>
          <p className="text-micro text-subtle">{fit}</p>
        </div>
      )}
    </div>
  );
}
