import { notFound } from 'next/navigation';
import { requireMember } from '@/lib/auth';
import OrderProgress from './OrderProgress';

export default async function ProcessingPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  if (!/^\d{1,18}$/.test(id)) {
    notFound();
  }
  await requireMember(`/orders/${id}/processing`);
  return (
    <main>
      <h1>주문 처리</h1>
      <OrderProgress orderId={Number(id)} />
    </main>
  );
}
