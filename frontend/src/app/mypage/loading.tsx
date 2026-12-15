import { Bone } from '@/components/skeleton/Bone';
import { MyPageSkeleton } from '@/components/skeleton/MyPageSkeleton';

// 피그마 05 My Page · Loading(29:2355). 마이페이지 아래 화면 중 자기 loading이 없는 곳(사이즈 관리 등)도 이 뼈대가 보인다
export default function Loading() {
  return (
    <MyPageSkeleton>
      <div className="flex flex-col gap-0.5 border-t-2 border-brand py-7">
        <Bone className="h-[17px] w-[55px]" />
        <Bone className="h-3 w-[104px]" />
      </div>
    </MyPageSkeleton>
  );
}
