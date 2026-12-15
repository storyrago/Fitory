import { LADDER, ladderDots, ladderTicks, type Ladder } from '@/lib/size';
import type { CategoryCode } from '@/lib/types';

/**
 * 파란 사이즈 추천 카드 위에 그리므로 흰 선과 라임 점을 쓴다.
 * 상품 사이즈표를 가로 눈금으로 그리고, 옷 한 벌당 점 하나를 그 위치에 찍는다.
 * 채운 점은 구매한 옷, 세모는 다른 카테고리(아우터를 볼 때의 상의) 구매 기록, 빈 점은 평소 사이즈다. 위치 숫자는 쓰지 않는다.
 */
export default function SizeLadder({
  ladder,
  highlighted,
  category,
}: {
  ladder: Ladder;
  highlighted: string[];
  category: CategoryCode;
}) {
  const ticks = ladderTicks(ladder.sizeLabels);
  const dots = ladderDots(ladder, category);
  const rows = dots.reduce((max, d) => Math.max(max, d.row + 1), 1);
  const lineY = 16 + rows * LADDER.rowGap;
  const height = lineY + 22;
  const label =
    category === 'OUTER'
      ? '사이즈 사다리. 채운 점은 구매한 아우터, 세모는 구매한 상의, 빈 점은 평소 사이즈의 위치'
      : '사이즈 사다리. 채운 점은 구매한 옷, 빈 점은 평소 사이즈의 위치';

  return (
    <svg className="size-ladder w-full" viewBox={`0 0 ${LADDER.width} ${height}`} role="img" aria-label={label}>
      <line x1={LADDER.pad} x2={LADDER.width - LADDER.pad} y1={lineY} y2={lineY} stroke="rgba(255,255,255,0.6)" />
      {ticks.map((t) => {
        const strong = highlighted.includes(t.label);
        return (
          <g key={t.label}>
            <line x1={t.x} x2={t.x} y1={lineY - 4} y2={lineY + 4} stroke="rgba(255,255,255,0.6)" />
            <text x={t.x} y={lineY + 18} textAnchor="middle" fontSize="12" fontWeight={strong ? 700 : 400}
                  fill={strong ? '#ffffff' : 'rgba(255,255,255,0.7)'}>
              {t.label}
            </text>
          </g>
        );
      })}
      {dots.map((d) => {
        const cy = lineY - 10 - d.row * LADDER.rowGap;
        if (d.triangle) {
          return (
            <polygon key={d.key} className="ladder-dot" data-cross="true"
                     points={`${d.x},${cy - 5} ${d.x - 5},${cy + 4} ${d.x + 5},${cy + 4}`} fill="#b9fc01" stroke="#b9fc01"
                     strokeWidth={1.5}>
              <title>{d.name}</title>
            </polygon>
          );
        }
        return (
          <circle key={d.key} className="ladder-dot" data-usual={d.hollow ? 'true' : undefined} cx={d.x} cy={cy}
                  r={5} fill={d.hollow ? 'none' : '#b9fc01'} stroke={d.hollow ? '#ffffff' : '#b9fc01'} strokeWidth={1.5}>
            <title>{d.name}</title>
          </circle>
        );
      })}
    </svg>
  );
}
