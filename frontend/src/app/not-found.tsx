import Link from 'next/link';
import { buttonClass } from '@/components/ui/Button';

// 피그마 Not Found(40:9446). 그림 Illus/404(40:7919)는 "404" 글자와 줄자 눈금으로 되어 있다
export default function NotFound() {
  return (
    <main className="flex flex-col items-center gap-5 pt-20 pb-10 text-center">
      <div aria-hidden="true" className="flex flex-col items-center gap-1">
        <p className="font-display text-[72px] font-black text-brand">404</p>
        {/* eslint-disable-next-line @next/next/no-img-element -- 고정 크기 SVG라 최적화가 필요 없다 */}
        <img src="/illustrations/404-ruler.svg" alt="" width={200} height={12} />
      </div>
      <div className="flex flex-col gap-1.5">
        <h1 className="text-body font-bold">찾을 수 없습니다</h1>
        <p className="text-small text-muted">주소가 바뀌었거나 없는 화면입니다.</p>
      </div>
      <Link href="/" className={buttonClass('primary', 'w-60')}>
        메인으로
      </Link>
    </main>
  );
}
