'use client';

import Link from 'next/link';
import { useEffect, useState, type FormEvent } from 'react';
import { cancelFormError, REASONS, selectedLines, SHIPPING_DEDUCTED_NOTICE } from '@/lib/cancel';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import { won } from '@/lib/format';
import type { CancelReason, OrderDetail, RefundQuote } from '@/lib/types';
import { buttonClass } from '@/components/ui/Button';
import { SelectBox } from '@/components/purchase/SelectBox';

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
    <form onSubmit={submit} className="flex flex-col gap-10">
      <ul className="border-t border-hairline" aria-label="취소할 상품">
        {order.lines
          .filter((l) => l.cancellableQuantity > 0)
          .map((l) => (
            <li key={l.orderLineId} className="flex items-center justify-between gap-6 border-b border-hairline py-5">
              <div className="flex flex-col gap-1">
                <p className="text-caption text-muted">{l.brandName}</p>
                <p>
                  {l.productName} / {l.sizeLabel} ({won(l.unitPrice)})
                </p>
              </div>
              <p className="flex shrink-0 items-center gap-2.5 text-small text-muted">
                <SelectBox
                  className="w-[88px]"
                  aria-label={`${l.productName} 취소 수량`}
                  value={quantities[l.orderLineId] ?? 0}
                  onChange={(e) => setQuantities((prev) => ({ ...prev, [l.orderLineId]: Number(e.target.value) }))}
                >
                  {Array.from({ length: l.cancellableQuantity + 1 }, (_, n) => (
                    <option key={n} value={n}>
                      {n}
                    </option>
                  ))}
                </SelectBox>
                / 최대 {l.cancellableQuantity}개
              </p>
            </li>
          ))}
      </ul>

      <div className="flex flex-col gap-2">
        <label htmlFor="reasonCode" className="text-small font-bold">
          취소 사유
        </label>
        <SelectBox
          id="reasonCode"
          className="w-full"
          value={reasonCode}
          onChange={(e) => setReasonCode(e.target.value as CancelReason | '')}
        >
          <option value="">선택해 주세요</option>
          {REASONS.map((r) => (
            <option key={r.code} value={r.code}>
              {r.label}
            </option>
          ))}
        </SelectBox>
      </div>
      {reasonCode === 'OTHER' && (
        <div className="flex flex-col gap-2">
          <label htmlFor="reasonDetail" className="text-small font-bold">
            사유 입력
          </label>
          <textarea
            id="reasonDetail"
            maxLength={200}
            value={reasonDetail}
            onChange={(e) => setReasonDetail(e.target.value)}
            className="min-h-[120px] rounded-md border border-hairline bg-white px-4 py-3.5 text-body focus:border-brand focus:outline-none"
          />
        </div>
      )}

      {shownQuote && (
        <section aria-label="환불 예정" className="flex flex-col border-t-2 border-brand pt-2">
          <p className="py-3.5">취소 상품 금액 {won(shownQuote.cancelItemsAmount)}</p>
          <p className="bg-lime px-4 py-3.5">
            <strong className="text-title font-bold text-brand">환불 예정액 {won(shownQuote.refundAmount)}</strong>
          </p>
          {shownQuote.shippingFeeDeducted && <p className="pt-3 text-small text-muted">{SHIPPING_DEDUCTED_NOTICE}</p>}
        </section>
      )}
      {error && (
        <p className="text-small text-danger" role="alert">
          {error}
        </p>
      )}
      <div className="flex items-center gap-5">
        <button type="submit" className={buttonClass('primary', 'h-14! w-60')} disabled={submitting}>
          취소 신청하기
        </button>
        <Link href={`/mypage/orders/${order.id}`} className="text-small font-bold text-brand underline">
          돌아가기
        </Link>
      </div>
    </form>
  );
}
