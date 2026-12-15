import { requireMember } from '@/lib/auth';
import { orderApi } from '@/lib/server-api';
import type { Cart } from '@/lib/types';
import { PageHeading } from '@/components/purchase/PageHeading';
import CartView from './CartView';

export default async function CartPage() {
  await requireMember('/cart');
  let cart: Cart | null = null;
  try {
    cart = await orderApi<Cart>('/api/carts/me');
  } catch {
    // order가 내려가 있어도 화면은 뜬다
    cart = null;
  }
  return (
    <div className="flex flex-col gap-6">
      <PageHeading label="CART" title="장바구니" />
      {cart ? (
        <CartView initial={cart.items} />
      ) : (
        <p className="text-small text-danger">장바구니를 불러올 수 없습니다. 잠시 후 다시 시도해 주세요.</p>
      )}
    </div>
  );
}
