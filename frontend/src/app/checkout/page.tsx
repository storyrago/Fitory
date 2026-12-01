import Link from 'next/link';
import { requireMember } from '@/lib/auth';
import { parseItems } from '@/lib/checkout';
import { memberApi } from '@/lib/server-api';
import type { Address } from '@/lib/types';
import CheckoutForm from './CheckoutForm';

export default async function CheckoutPage({
  searchParams,
}: {
  searchParams: Promise<{ items?: string; from?: string }>;
}) {
  const { items: itemsValue, from } = await searchParams;
  const query = new URLSearchParams();
  if (itemsValue) query.set('items', itemsValue);
  if (from) query.set('from', from);
  await requireMember(`/checkout?${query.toString()}`);

  const items = parseItems(itemsValue);
  if (!items) {
    return (
      <main>
        <h1>주문서</h1>
        <p className="notice">주문할 상품이 없습니다.</p>
      </main>
    );
  }
  const addresses = await memberApi<Address[]>('/api/members/me/addresses');
  return (
    <main>
      <h1>주문서</h1>
      {addresses.length === 0 ? (
        <p className="notice">
          배송지를 먼저 등록해 주세요. <Link href="/mypage/addresses">배송지 관리</Link>
        </p>
      ) : (
        <CheckoutForm items={items} fromCart={from === 'cart'} addresses={addresses} />
      )}
    </main>
  );
}
