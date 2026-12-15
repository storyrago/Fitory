import { notFound } from 'next/navigation';
import ReviewForm from '@/components/review/ReviewForm';
import { MyPageHeading, MyPageLayout } from '@/components/mypage/MyPageLayout';
import { requireMember } from '@/lib/auth';
import { ApiError, orderApi } from '@/lib/server-api';
import type { OrderDetail } from '@/lib/types';

const ID = /^\d{1,18}$/;

/** 피그마 Review Write(40:5780). 주문 상세의 [후기 쓰기]에서 온다. 줄이 그 주문에 없으면 404. 쓸 수 있는지는 저장할 때 서버가 본다. */
export default async function NewReviewPage({
  searchParams,
}: {
  searchParams: Promise<{ orderId?: string; lineId?: string }>;
}) {
  const { orderId, lineId } = await searchParams;
  if (!ID.test(orderId ?? '') || !ID.test(lineId ?? '')) {
    notFound();
  }
  await requireMember(`/mypage/reviews/new?orderId=${orderId}&lineId=${lineId}`);
  let order: OrderDetail;
  try {
    order = await orderApi<OrderDetail>(`/api/orders/${orderId}`);
  } catch (e) {
    if (e instanceof ApiError && e.status === 404) {
      notFound();
    }
    throw e;
  }
  const line = order.lines.find((l) => l.orderLineId === Number(lineId));
  if (!line) {
    notFound();
  }
  return (
    <MyPageLayout active="reviews">
      <MyPageHeading label="REVIEW" title="후기 쓰기" />
      <ReviewForm orderId={order.id} orderLineId={line.orderLineId}
                  label={`${line.brandName} ${line.productName} / ${line.sizeLabel}`} />
    </MyPageLayout>
  );
}
