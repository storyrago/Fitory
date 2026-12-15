'use client';

import { useRouter } from 'next/navigation';
import { useState } from 'react';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import { buttonClass } from '@/components/ui/Button';

export default function WithdrawButton({ orderId, cancellationId }: { orderId: number; cancellationId: number }) {
  const router = useRouter();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function withdraw() {
    setBusy(true);
    const result = await request('POST', `/api/orders/${orderId}/cancellations/${cancellationId}/withdraw`);
    setBusy(false);
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    // 이미 승인이나 거절된 경우에도 최신 상태를 보여 준다
    setError(result.ok ? '' : result.error.message);
    router.refresh();
  }

  return (
    <div className="mt-2 flex flex-col gap-2">
      <button type="button" className={buttonClass('outline', 'w-[120px]')} onClick={withdraw} disabled={busy}>
        신청 철회
      </button>
      {error && (
        <p className="text-small text-danger" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
