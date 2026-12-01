import type { OrderItem } from './types';

const MAX_ITEMS = 50;

/** 주문서 주소에 품목을 싣는 형식. "사이즈옵션번호:수량"을 쉼표로 잇는다. 예: "12:2,15:1" */
export function itemsParam(items: OrderItem[]): string {
  return items.map((i) => `${i.variantId}:${i.quantity}`).join(',');
}

/** 주소의 품목을 읽는다. 형식이 틀리면 null. 서버도 같은 규칙으로 다시 검사한다. */
export function parseItems(value: string | undefined | null): OrderItem[] | null {
  if (!value) {
    return null;
  }
  const items: OrderItem[] = [];
  const seen = new Set<number>();
  for (const part of value.split(',')) {
    const match = /^(\d{1,18}):(\d{1,2})$/.exec(part);
    if (!match) {
      return null;
    }
    const variantId = Number(match[1]);
    const quantity = Number(match[2]);
    if (quantity < 1 || quantity > 10 || seen.has(variantId)) {
      return null;
    }
    seen.add(variantId);
    items.push({ variantId, quantity });
  }
  return items.length <= MAX_ITEMS ? items : null;
}

export function checkoutHref(items: OrderItem[], fromCart: boolean): string {
  return `/checkout?items=${itemsParam(items)}${fromCart ? '&from=cart' : ''}`;
}
