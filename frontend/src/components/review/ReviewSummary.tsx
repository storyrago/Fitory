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
  return (
    <p className="review-summary">
      <strong>{headline}</strong>
      {fit && <> · {fit}</>}
    </p>
  );
}
