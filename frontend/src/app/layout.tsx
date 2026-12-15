import type { Metadata } from 'next';
import localFont from 'next/font/local';
import { Unbounded } from 'next/font/google';
import Footer from '@/components/Footer';
import Header from '@/components/Header';
import './globals.css';

const pretendard = localFont({
  src: './fonts/PretendardVariable.woff2',
  weight: '45 920',
  variable: '--font-pretendard',
  display: 'swap',
});

const unbounded = Unbounded({
  subsets: ['latin'],
  weight: ['700', '900'],
  variable: '--font-unbounded',
  display: 'swap',
});

export const metadata: Metadata = {
  title: 'Fitory',
  description: '구매 기록이 곧 내 사이즈 기록인 쇼핑몰',
};

// 모든 화면이 요청마다 쿠키와 최신 데이터를 읽는다. 빌드할 때 미리 그리지 않는다
export const dynamic = 'force-dynamic';

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="ko" className={`${pretendard.variable} ${unbounded.variable}`}>
      <body>
        <Header />
        {/* 각 화면이 <main>을 그리므로 여기서는 div로 감싼다 */}
        <div className="mx-auto w-[1280px] flex-1 pt-10 pb-20">{children}</div>
        <Footer />
      </body>
    </html>
  );
}
