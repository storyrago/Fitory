import { won } from './format.ts';
import { SEASON_NAMES, seasonText, type Season } from './material.ts';

export type DiscountReason =
  | { kind: 'OFF_SEASON'; productSeasons: Season[]; currentSeason: Season }
  | {
      kind: 'OVERSTOCK';
      stock: number;
      sold30Days: number;
      daysOfSupply: number | null;
      compareDays: number;
      compareSeason: Season | null;
    }
  | { kind: 'BROKEN_SIZES'; soldOut: string[]; available: string[] }
  | { kind: 'LONG_DISCOUNT'; windowDays: number; fullPriceDays: number };

export type PricePoint = { from: string; to: string | null; listPrice: number; discountRate: number; salePrice: number };

export type PriceInsight = { evaluated: boolean; reasons: DiscountReason[]; priceHistory: PricePoint[] };

export const INSIGHT_TITLE = '할인 사유로 보이는 점';
export const INSIGHT_NOTICE = '가격·재고·판매 기록으로 추정한 내용이에요. 판매자가 밝힌 할인 이유와 다를 수 있어요.';
export const NO_REASON_TEXT = '뚜렷한 사유를 찾지 못했어요';
export const INSIGHT_ERROR_TEXT = '분석을 불러오지 못했어요. 잠시 후 다시 시도해 주세요';

/**
 * 사유 하나의 제목과 근거 문장. 사실과 수치만 쓰고 판매사의 의도, 법적 평가, 구매 압박은 쓰지 않는다(설계서 7장).
 * 계절 이름은 모두 받침으로 끝나 "이에요", "이"를 붙인다.
 */
export function reasonView(reason: DiscountReason): { title: string; detail: string } {
  switch (reason.kind) {
    case 'OFF_SEASON':
      return {
        title: '이 상품의 계절이 지났어요',
        detail: `${seasonText(reason.productSeasons)} 상품이에요. 지금은 ${SEASON_NAMES[reason.currentSeason]}이에요.`,
      };
    case 'OVERSTOCK': {
      const head = `남은 재고 ${reason.stock}벌, `;
      if (reason.daysOfSupply === null) {
        return { title: '재고가 많이 남아 있어요', detail: `${head}최근 30일 동안 판매 기록이 없어요.` };
      }
      const compare = reason.compareSeason
        ? ` ${SEASON_NAMES[reason.compareSeason]}이 끝날 때까지 ${reason.compareDays}일 남았어요.`
        : '';
      return {
        title: '재고가 많이 남아 있어요',
        detail: `${head}최근 30일 판매 속도로 약 ${reason.daysOfSupply}일분이에요.${compare}`,
      };
    }
    case 'BROKEN_SIZES':
      return {
        title: '일부 사이즈가 품절이에요',
        detail: `${reason.soldOut.join(', ')} 사이즈가 품절이에요. ${reason.available.join(', ')} 사이즈는 남아 있어요.`,
      };
    case 'LONG_DISCOUNT':
      return {
        title: '오랫동안 할인 중이에요',
        detail: reason.fullPriceDays === 0
          ? `최근 ${reason.windowDays}일 동안 정가로 판 날이 없어요.`
          : `최근 ${reason.windowDays}일 중 정가로 판 날이 ${reason.fullPriceDays}일이에요.`,
      };
  }
}

export type ChartBox = { width: number; height: number; padding: number };

export type ChartGeometry = {
  path: string;
  minPrice: number;
  maxPrice: number;
  startDate: string;
  endDate: string;
  points: { x: number; y: number; date: string; salePrice: number }[];
};

const DAY_MS = 86_400_000;

function dayNumber(date: string): number {
  const [y, m, d] = date.split('-').map(Number);
  return Date.UTC(y, m - 1, d) / DAY_MS;
}

function round1(n: number): number {
  return Math.round(n * 10) / 10;
}

/**
 * 판매가의 계단 모양 선. 가로는 출시일부터 오늘까지, 세로는 가장 싼 값(아래)부터 가장 비싼 값(위)까지다.
 * 값이 하나뿐이면 가운데 수평선이다. 이력이 없으면 null.
 */
export function priceChart(history: PricePoint[], today: string, box: ChartBox): ChartGeometry | null {
  if (history.length === 0) {
    return null;
  }
  const start = history[0].from;
  const end = dayNumber(today) > dayNumber(start) ? today : start;
  const span = Math.max(1, dayNumber(end) - dayNumber(start));
  const prices = history.map((p) => p.salePrice);
  const minPrice = Math.min(...prices);
  const maxPrice = Math.max(...prices);
  const x = (date: string) => round1(box.padding + ((dayNumber(date) - dayNumber(start)) / span) * (box.width - 2 * box.padding));
  const y = (price: number) =>
    maxPrice === minPrice
      ? box.height / 2
      : round1(box.padding + ((maxPrice - price) / (maxPrice - minPrice)) * (box.height - 2 * box.padding));

  let path = `M ${x(start)} ${y(history[0].salePrice)}`;
  history.forEach((p, i) => {
    path += ` H ${x(p.to ?? end)}`;
    if (i + 1 < history.length) {
      path += ` V ${y(history[i + 1].salePrice)}`;
    }
  });
  return {
    path,
    minPrice,
    maxPrice,
    startDate: start,
    endDate: end,
    points: history.map((p) => ({ x: x(p.from), y: y(p.salePrice), date: p.from, salePrice: p.salePrice })),
  };
}

function dateText(date: string): string {
  return date.replaceAll('-', '.');
}

/** 그래프를 읽지 못하는 사람을 위한 한 문장. svg의 aria-label에 쓴다. */
export function historySummary(history: PricePoint[]): string {
  if (history.length === 0) {
    return '가격 이력이 없어요';
  }
  const first = history[0];
  const last = history[history.length - 1];
  if (history.length === 1) {
    return `${dateText(first.from)}부터 ${won(first.salePrice)}으로 바뀌지 않았어요.`;
  }
  return `${dateText(first.from)} ${won(first.salePrice)}에서 시작해 지금 ${won(last.salePrice)}이에요. 가격이 ${history.length - 1}번 바뀌었어요.`;
}

/** 서울 날짜(YYYY-MM-DD). 그래프의 오른쪽 끝이다. */
export function seoulToday(now: Date): string {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Seoul', year: 'numeric', month: '2-digit', day: '2-digit' })
    .format(now);
}
