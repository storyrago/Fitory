'use client';

import Link from 'next/link';
import { useEffect, useState, type FormEvent } from 'react';
import { cancelFormError, REASONS, selectedLines, SHIPPING_DEDUCTED_NOTICE } from '@/lib/cancel';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import { won } from '@/lib/format';
import type { CancelReason, OrderDetail, RefundQuote } from '@/lib/types';
import { buttonClass } from '@/components/ui/Button';

export default function CancelForm({ order }: { order: OrderDetail }) {
  const [quantities, setQuantities] = useState<Record<number, number>>({});
  const [reasonCode, setReasonCode] = useState<CancelReason | ''>('');
  const [reasonDetail, setReasonDetail] = useState('');
  const [quote, setQuote] = useState<RefundQuote | null>(null);
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const lines = selectedLines(quantities);
  const linesKey = JSON.stringify(lines);

  // 수량이 바뀔 때마다 서버에 환불 예정액을 묻는다. 계산은 서버(RefundPolicy)만 한다
  useEffect(() => {
    const picked = JSON.parse(linesKey);
    if (picked.length === 0) {
      return;
    }
    let stale = false;
    request<RefundQuote>('POST', `/api/orders/${order.id}/cancellations/preview`, { lines: picked }).then((result) => {
      if (stale || redirectToLoginIfExpired(result)) {
        return;
      }
      setQuote(result.ok ? result.data : null);
      setError(result.ok ? '' : result.error.message);
    });
    return () => {
      stale = true;
    };
  }, [linesKey, order.id]);

  const shownQuote = lines.length === 0 ? null : quote;

  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const message = cancelFormError(lines, reasonCode, reasonDetail);
    if (message) {
      setError(message);
      return;
    }
    setSubmitting(true);
    const result = await request('POST', `/api/orders/${order.id}/cancellations`, {
      lines,
      reasonCode,
      reasonDetail: reasonCode === 'OTHER' ? reasonDetail.trim() : null,
    });
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    if (!result.ok) {
      setSubmitting(false);
      setError(result.error.message);
      return;
    }
    window.location.href = `/mypage/orders/${order.id}`;
  }

  return (
    <form onSubmit={submit} className="form">
      <ul className="address-list" aria-label="취소할 상품">
        {order.lines
          .filter((l) => l.cancellableQuantity > 0)
          .map((l) => (
            <li key={l.orderLineId}>
              {l.brandName} {l.productName} / {l.sizeLabel} ({won(l.unitPrice)})
              <p>
                <select
                  aria-label={`${l.productName} 취소 수량`}
                  value={quantities[l.orderLineId] ?? 0}
                  onChange={(e) => setQuantities((prev) => ({ ...prev, [l.orderLineId]: Number(e.target.value) }))}
                >
                  {Array.from({ length: l.cancellableQuantity + 1 }, (_, n) => (
                    <option key={n} value={n}>
                      {n}
                    </option>
                  ))}
                </select>{' '}
                / 최대 {l.cancellableQuantity}개
              </p>
            </li>
          ))}
      </ul>

      <div className="field">
        <label htmlFor="reasonCode">취소 사유</label>
        <select id="reasonCode" value={reasonCode} onChange={(e) => setReasonCode(e.target.value as CancelReason | '')}>
          <option value="">선택해 주세요</option>
          {REASONS.map((r) => (
            <option key={r.code} value={r.code}>
              {r.label}
            </option>
          ))}
        </select>
      </div>
      {reasonCode === 'OTHER' && (
        <div className="field">
          <label htmlFor="reasonDetail">사유 입력</label>
          <textarea id="reasonDetail" maxLength={200} value={reasonDetail} onChange={(e) => setReasonDetail(e.target.value)} />
        </div>
      )}

      {shownQuote && (
        <section aria-label="환불 예정">
          <p>취소 상품 금액 {won(shownQuote.cancelItemsAmount)}</p>
          <p>
            <strong>환불 예정액 {won(shownQuote.refundAmount)}</strong>
          </p>
          {shownQuote.shippingFeeDeducted && <p>{SHIPPING_DEDUCTED_NOTICE}</p>}
        </section>
      )}
      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
      <button type="submit" className={buttonClass('primary')} disabled={submitting}>
        취소 신청하기
      </button>{' '}
      <Link href={`/mypage/orders/${order.id}`}>돌아가기</Link>
    </form>
  );
}
