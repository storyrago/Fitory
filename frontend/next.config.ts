import type { NextConfig } from 'next';

const nextConfig: NextConfig = {
  // docker 이미지에 필요한 파일만 담기 위해 독립 실행 형태로 빌드한다
  output: 'standalone',
};

export default nextConfig;
