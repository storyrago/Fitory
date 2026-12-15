'use client';

import { buttonClass } from '@/components/ui/Button';

// 서비스가 응답하지 않을 때 보여 준다. 상단 메뉴는 그대로 남는다.
// 피그마 Error · Load(40:9364). EmptyState와 같은 배치지만 제목(h1)과 primary 버튼이 필요해 직접 그린다
export default function ErrorPage({ reset }: { error: Error; reset: () => void }) {
  return (
    <main className="flex flex-col items-center gap-5 pt-20 pb-10 text-center">
      {/* eslint-disable-next-line @next/next/no-img-element -- 고정 크기 SVG라 최적화가 필요 없다 */}
      <img src="/illustrations/broken-tape.svg" alt="" width={160} height={120} />
      <div className="flex flex-col gap-1.5">
        <h1 className="text-body font-bold">잠시 후 다시 시도해 주세요</h1>
        <p className="text-small text-muted">서비스가 응답하지 않습니다.</p>
      </div>
      <button type="button" className={buttonClass('primary', 'w-60')} onClick={() => reset()}>
        다시 시도
      </button>
    </main>
  );
}
