'use client';

import { useRouter } from 'next/navigation';
import { useState } from 'react';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import { buttonClass } from '@/components/ui/Button';

export default function DecisionButtons({ id }: { id: number }) {
  const router = useRouter();
  const [rejecting, setRejecting] = useState(false);
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function decide(action: 'approve' | 'reject', body?: unknown) {
    setBusy(true);
    const result = await request('POST', `/api/admin/cancellations/${id}/${action}`, body);
    setBusy(false);
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    // 고객이 먼저 철회한 경우에도 최신 목록을 보여 준다
    setError(result.ok ? '' : result.error.message);
    router.refresh();
  }

  function reject() {
    if (reason.trim() === '') {
      setError('거절 사유를 입력해 주세요.');
      return;
    }
    decide('reject', { reason: reason.trim() });
  }

  return (
    <div className="actions">
      <button type="button" className={buttonClass('primary')} onClick={() => decide('approve')} disabled={busy}>
        승인
      </button>
      {rejecting ? (
        <>
          <label htmlFor={`reject-${id}`}>거절 사유</label>
          <input id={`reject-${id}`} type="text" maxLength={200} value={reason} onChange={(e) => setReason(e.target.value)} />
          <button type="button" className={buttonClass('outline')} onClick={reject} disabled={busy}>
            거절하기
          </button>
        </>
      ) : (
        <button type="button" className={buttonClass('outline')} onClick={() => setRejecting(true)} disabled={busy}>
          거절
        </button>
      )}
      {error && (
        <p className="form-error" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
