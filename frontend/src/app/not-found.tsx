import Link from 'next/link';
import { buttonClass } from '@/components/ui/Button';

export default function NotFound() {
  return (
    <main className="notice">
      <h1>찾을 수 없습니다</h1>
      <p>주소가 바뀌었거나 없는 화면입니다.</p>
      <Link href="/" className={buttonClass('primary')}>
        메인으로
      </Link>
    </main>
  );
}
