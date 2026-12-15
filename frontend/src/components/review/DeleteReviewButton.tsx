'use client';

import { useRouter } from 'next/navigation';
import { useState } from 'react';
import { redirectToLoginIfExpired, request } from '@/lib/client-api';
import { reviewErrorText } from '@/lib/review';
import { buttonClass } from '@/components/ui/Button';

type Props = {
  reviewId: number;
  after: string;
  /** 버튼 모양. 비우면 테두리 버튼이다 */
  className?: string;
};

/** 확인 창 없이 바로 지운다. 지운 뒤 같은 줄에 다시 쓸 수 있다. */
export default function DeleteReviewButton({ reviewId, after, className }: Props) {
  const router = useRouter();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function remove() {
    setBusy(true);
    const result = await request('DELETE', `/api/reviews/${reviewId}`);
    setBusy(false);
    if (redirectToLoginIfExpired(result)) {
      return;
    }
    if (!result.ok && result.status !== 404) {
      setError(reviewErrorText(result.status, result.error));
      return;
    }
    router.push(after);
    router.refresh();
  }

  return (
    <>
      <button type="button" className={className ?? buttonClass('outline')} onClick={remove} disabled={busy}>
        삭제
      </button>
      {error && (
        <p className="text-caption text-danger" role="alert">
          {error}
        </p>
      )}
    </>
  );
}
