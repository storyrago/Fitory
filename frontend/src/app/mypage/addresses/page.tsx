import { requireMember } from '@/lib/auth';
import { memberApi } from '@/lib/server-api';
import type { Address } from '@/lib/types';
import AddressManager from './AddressManager';

export default async function AddressesPage() {
  await requireMember('/mypage/addresses');
  const addresses = await memberApi<Address[]>('/api/members/me/addresses');
  return (
    <main>
      <h1>배송지 관리</h1>
      <AddressManager initial={addresses} />
    </main>
  );
}
