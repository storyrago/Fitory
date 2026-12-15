import Link from 'next/link';
import { requireMember } from '@/lib/auth';
import { parseItems } from '@/lib/checkout';
import { memberApi } from '@/lib/server-api';
import type { Address } from '@/lib/types';
import { PageHeading } from '@/components/purchase/PageHeading';
import CheckoutForm from './CheckoutForm';

const NOTICE = 'text-small font-bold text-brand';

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
      <div className="flex flex-col gap-12 pt-8 pb-20">
        <PageHeading size="hero" label="CHECKOUT" title="주문서" />
        <p className={NOTICE}>주문할 상품이 없습니다.</p>
      </div>
    );
  }
  const addresses = await memberApi<Address[]>('/api/members/me/addresses');
  return (
    <div className="flex flex-col gap-12 pt-8 pb-20">
      <PageHeading size="hero" label="CHECKOUT" title="주문서" />
      {addresses.length === 0 ? (
        <p className={NOTICE}>
          배송지를 먼저 등록해 주세요.{' '}
          <Link href="/mypage/addresses" className="underline">
            배송지 관리
          </Link>
        </p>
      ) : (
        <CheckoutForm items={items} fromCart={from === 'cart'} addresses={addresses} />
      )}
    </div>
  );
}
