'use client';

import { buttonClass } from '@/components/ui/Button';

// 서비스가 응답하지 않을 때 보여 준다. 상단 메뉴는 그대로 남는다
export default function ErrorPage({ reset }: { error: Error; reset: () => void }) {
  return (
    <main className="notice">
      <h1>잠시 후 다시 시도해 주세요</h1>
      <p>서비스가 응답하지 않습니다.</p>
      <button type="button" className={buttonClass('primary')} onClick={() => reset()}>
        다시 시도
      </button>
    </main>
  );
}
