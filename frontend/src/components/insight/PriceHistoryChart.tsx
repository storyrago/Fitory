import { won } from '@/lib/format';
import { historySummary, priceChart, seoulToday, type PricePoint } from '@/lib/insight';

const BOX = { width: 600, height: 160, padding: 16 };

/** 출시부터 오늘까지의 판매가 계단 선. 읽기 어려운 사람을 위해 svg 이름에 한 문장 요약을 단다. */
export default function PriceHistoryChart({ history }: { history: PricePoint[] }) {
  const chart = priceChart(history, seoulToday(new Date()), BOX);
  if (!chart) {
    return null;
  }
  return (
    <figure className="price-chart flex w-full flex-col gap-3">
      <div className="flex items-start justify-between gap-4">
        <figcaption className="text-small font-bold">가격 이력 (판매가)</figcaption>
        <p className="text-caption text-muted">
          가장 높을 때 {won(chart.maxPrice)}, 가장 낮을 때 {won(chart.minPrice)}
        </p>
      </div>
      <svg
        viewBox={`0 0 ${BOX.width} ${BOX.height}`}
        role="img"
        aria-label={historySummary(history)}
        className="w-full text-ink"
      >
        <path d={chart.path} fill="none" stroke="currentColor" strokeWidth={2} />
        {chart.points.map((p) => (
          <g key={p.date}>
            <title>{`${p.date.replaceAll('-', '.')} ${won(p.salePrice)}`}</title>
            <circle cx={p.x} cy={p.y} r={4} fill="currentColor" />
            {/* 점보다 넓은 투명 원으로 마우스를 올리기 쉽게 한다 */}
            <circle className="price-chart-hit" cx={p.x} cy={p.y} r={12} fill="transparent" />
          </g>
        ))}
      </svg>
      <div className="price-chart-axis flex justify-between text-micro text-subtle">
        <span>{chart.startDate.replaceAll('-', '.')}</span>
        <span>오늘</span>
      </div>
    </figure>
  );
}
