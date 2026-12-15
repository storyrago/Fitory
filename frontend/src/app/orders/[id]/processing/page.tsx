import { notFound } from 'next/navigation';
import { requireMember } from '@/lib/auth';
import { PageHeading } from '@/components/purchase/PageHeading';
import OrderProgress from './OrderProgress';

export default async function ProcessingPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,18}$/.test(id)) {
    notFound();
  }
  await requireMember(`/orders/${id}/processing`);
  return (
    <div className="mx-auto flex w-[640px] flex-col items-center gap-10 pt-20 pb-[120px] text-center">
      <PageHeading size="hero" label="ORDER" title="주문 처리" />
      <OrderProgress orderId={Number(id)} />
    </div>
  );
}
