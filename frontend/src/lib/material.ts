export type Fiber =
  | 'COTTON' | 'POLYESTER' | 'NYLON' | 'WOOL' | 'ACRYLIC' | 'RAYON' | 'LINEN' | 'POLYURETHANE' | 'CASHMERE' | 'MODAL';
export type Season = 'SPRING' | 'SUMMER' | 'FALL' | 'WINTER';
export type Thickness = 'THIN' | 'MEDIUM' | 'THICK';
export type Sheerness = 'NONE' | 'SLIGHT' | 'SHEER';
export type Stretch = 'NONE' | 'SLIGHT' | 'GOOD';
export type Material = { fiber: Fiber; percent: number };

/** 상품 상세 응답에서 소재 표에 쓰는 칸. */
export type MaterialFields = {
  category: string;
  thickness: Thickness | null;
  sheerness: Sheerness | null;
  stretch: Stretch | null;
  hasLining: boolean | null;
  materials: Material[];
  seasons: Season[];
};

export type MaterialRow = { label: string; value: string };

export const FIBER_NAMES: Record<Fiber, string> = {
  COTTON: '면', POLYESTER: '폴리에스터', NYLON: '나일론', WOOL: '울', ACRYLIC: '아크릴',
  RAYON: '레이온', LINEN: '린넨', POLYURETHANE: '폴리우레탄', CASHMERE: '캐시미어', MODAL: '모달',
};

export const SEASON_NAMES: Record<Season, string> = { SPRING: '봄', SUMMER: '여름', FALL: '가을', WINTER: '겨울' };

const SEASON_ORDER: Season[] = ['SPRING', 'SUMMER', 'FALL', 'WINTER'];
const THICKNESS_NAMES: Record<Thickness, string> = { THIN: '얇음', MEDIUM: '보통', THICK: '두꺼움' };
const SHEERNESS_NAMES: Record<Sheerness, string> = { NONE: '없음', SLIGHT: '약간 있음', SHEER: '있음' };
const STRETCH_NAMES: Record<Stretch, string> = { NONE: '없음', SLIGHT: '약간 있음', GOOD: '좋음' };

/** API가 비율 순서로 주므로 순서를 바꾸지 않는다. */
export function materialText(materials: Material[]): string {
  return materials.map((m) => `${FIBER_NAMES[m.fiber]} ${m.percent}%`).join(', ');
}

export function seasonText(seasons: Season[]): string {
  if (seasons.length === SEASON_ORDER.length) {
    return '사계절';
  }
  return SEASON_ORDER.filter((s) => seasons.includes(s)).map((s) => SEASON_NAMES[s]).join('·');
}

/** 값이 없는 항목은 줄을 만들지 않는다. 안감은 아우터만 값이 있다. */
export function materialRows(p: MaterialFields): MaterialRow[] {
  const rows: MaterialRow[] = [];
  if (p.materials.length > 0) rows.push({ label: '소재', value: materialText(p.materials) });
  if (p.thickness) rows.push({ label: '두께감', value: THICKNESS_NAMES[p.thickness] });
  if (p.sheerness) rows.push({ label: '비침', value: SHEERNESS_NAMES[p.sheerness] });
  if (p.stretch) rows.push({ label: '신축성', value: STRETCH_NAMES[p.stretch] });
  if (p.hasLining !== null) rows.push({ label: '안감', value: p.hasLining ? '있음' : '없음' });
  if (p.seasons.length > 0) rows.push({ label: '계절', value: seasonText(p.seasons) });
  return rows;
}
