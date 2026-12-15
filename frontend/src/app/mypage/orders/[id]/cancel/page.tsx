import Link from 'next/link';
import { notFound } from 'next/navigation';
import { requireMember } from '@/lib/auth';
import { ApiError, orderApi } from '@/lib/server-api';
import type { OrderDetail } from '@/lib/types';
import { PageHeading } from '@/components/purchase/PageHeading';
import CancelForm from './CancelForm';

export default async function CancelPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,18}$/.test(id)) {
    notFound();
  }
  await requireMember(`/mypage/orders/${id}/cancel`);
  let order: OrderDetail;
  try {
    order = await orderApi<OrderDetail>(`/api/orders/${id}`);
  } catch (e) {
    if (e instanceof ApiError && e.status === 404) {
      notFound();
    }
    throw e;
  }
  return (
    <div className="mx-auto flex w-[800px] flex-col gap-10 pt-8 pb-20">
      <PageHeading size="hero" label="CANCEL" title="취소 신청">
        <p className="text-small text-muted">주문 번호 {order.id}</p>
      </PageHeading>
      {order.cancellable ? (
        <CancelForm order={order} />
      ) : (
        <p>
          지금은 취소를 신청할 수 없는 주문입니다.{' '}
          <Link href={`/mypage/orders/${order.id}`} className="text-small font-bold text-brand underline">
            주문 상세로
          </Link>
        </p>
      )}
    </div>
  );
}
