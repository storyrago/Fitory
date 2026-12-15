/** 목록 대신 보이는 안내 한 줄(재시도, 잘못된 검색어 등). */
export default function Notice({ children }: { children: React.ReactNode }) {
  return <p className="notice py-20 text-center text-body font-bold">{children}</p>;
}
