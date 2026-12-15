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
      <button type="submit" aria-label="검색" className="shrink-0 cursor-pointer">
        {/* eslint-disable-next-line @next/next/no-img-element -- 피그마 아이콘(icon/search) */}
        <img src="/icons/search.svg" alt="" width={24} height={24} />
      </button>
    </form>
  );
}
