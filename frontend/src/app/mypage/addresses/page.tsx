import { requireMember } from '@/lib/auth';
import { memberApi } from '@/lib/server-api';
import type { Address } from '@/lib/types';
import { MyPageHeading, MyPageLayout } from '@/components/mypage/MyPageLayout';
import AddressManager from './AddressManager';

/** 피그마 My Addresses(40:8461), 빈 상태(40:12665). */
export default async function AddressesPage() {
  await requireMember('/mypage/addresses');
  const addresses = await memberApi<Address[]>('/api/members/me/addresses');
  return (
    <MyPageLayout active="addresses">
      <MyPageHeading label="ADDRESS" title="배송지 관리" />
      <AddressManager initial={addresses} />
    </MyPageLayout>
  );
}
