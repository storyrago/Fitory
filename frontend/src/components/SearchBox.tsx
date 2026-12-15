/** 모든 화면 위의 검색창. 자바스크립트 없이도 /search?q=로 간다. */
export default function SearchBox() {
  return (
    <form
      action="/search"
      role="search"
      className="flex h-14 min-w-0 flex-1 items-center gap-3 rounded-md bg-white pr-[18px] pl-5"
    >
      <input
        type="search"
        name="q"
        aria-label="검색어"
        maxLength={50}
        placeholder="상품, 브랜드, 소재"
        required
        className="h-full min-w-0 flex-1 bg-transparent text-body text-ink placeholder:text-subtle focus:outline-none"
      />
      <button type="submit" aria-label="검색" className="cursor-pointer text-brand">
        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" aria-hidden="true">
          <circle cx="11" cy="11" r="7" stroke="currentColor" strokeWidth="2.2" />
          <path d="m16.5 16.5 4 4" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" />
        </svg>
      </button>
    </form>
  );
}
