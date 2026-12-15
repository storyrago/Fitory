/** 품절 표시. ProductCard의 품절 배지와 같은 모양(ink 바탕, 흰 글자, 모서리 4). */
export function SoldOutBadge() {
  return <span className="rounded-sm bg-ink px-2 py-1 text-micro font-bold text-white">품절</span>;
}
