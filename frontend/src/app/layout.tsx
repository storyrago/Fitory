import type { Metadata } from 'next';
import Header from '@/components/Header';
import './globals.css';

export const metadata: Metadata = {
  title: 'Fitory',
  description: '구매 기록이 곧 내 사이즈 기록인 쇼핑몰',
};

// 모든 화면이 요청마다 쿠키와 최신 데이터를 읽는다. 빌드할 때 미리 그리지 않는다
export const dynamic = 'force-dynamic';

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="ko">
      <body>
        <Header />
        <div className="container">{children}</div>
      </body>
    </html>
  );
}
