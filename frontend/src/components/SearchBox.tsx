/** 모든 화면 위의 검색창. 자바스크립트 없이도 /search?q=로 간다. */
export default function SearchBox() {
  return (
    <form action="/search" role="search" className="search-box">
      <input type="search" name="q" aria-label="검색어" maxLength={50} placeholder="상품, 브랜드, 소재" required />
      <button type="submit">검색</button>
    </form>
  );
}
