/** 피그마 Skeleton 막대. 크기와 둥글기는 className으로 준다. */
export function Bone({ className = '' }: { className?: string }) {
  return <span className={`block shrink-0 rounded-sm bg-skeleton ${className}`} />;
}
