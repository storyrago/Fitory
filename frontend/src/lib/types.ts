import type { Material, Season, Sheerness, Stretch, Thickness } from './material.ts';

export type FieldError = { field: string; message: string };
export type ErrorBody = { code: string; message: string; fieldErrors: FieldError[]; detail?: unknown };

export type MemberRole = 'USER' | 'ADMIN';

export type Member = { id: number; email: string; name: string; phone: string; createdAt: string; role: MemberRole };

export type Address = {
  id: number;
  label: string;
  recipient: string;
  phone: string;
  zipcode: string;
  address1: string;
  address2: string | null;
  defaultAddress: boolean;
};

export type CategoryCode = 'TOP' | 'OUTER' | 'BOTTOM';
export type Category = { code: CategoryCode; name: string; subTypes: { code: string; name: string }[] };

export type ProductSummary = {
  id: number;
  brandName: string;
  name: string;
  mainImage: string | null;
  listPrice: number;
  discountRate: number;
  salePrice: number;
  soldOut: boolean;
};

/** 상품 목록·검색·브랜드·찜 목록의 카드. 별점은 후기가 없으면 null이다. */
export type ProductListItem = ProductSummary & {
  brandId: number;
  status: 'ON_SALE' | 'STOPPED';
  ratingAverage: number | null;
  reviewCount: number;
  wishCount: number;
  wished: boolean;
};

export type ProductList = { items: ProductListItem[]; totalCount: number; totalPages: number; page: number };

export type WishState = { wished: boolean; wishCount: number };

export type Brand = { id: number; name: string };

export type ProductDetail = {
  id: number;
  name: string;
  description: string;
  category: CategoryCode;
  categoryName: string;
  subType: string;
  subTypeName: string;
  fit: string;
  fitName: string;
  silhouette: string | null;
  listPrice: number;
  discountRate: number;
  salePrice: number;
  status: 'ON_SALE' | 'STOPPED';
  brand: { id: number; name: string };
  images: { type: 'MAIN' | 'SUB' | 'DETAIL'; path: string }[];
  sizeChart: {
    items: { code: string; name: string }[];
    sizes: { variantId: number; label: string; values: Record<string, number> }[];
  };
  stocks: { variantId: number; label: string; status: 'SOLD_OUT' | 'LOW' | 'AVAILABLE'; remaining: number | null }[];
  thickness: Thickness | null;
  sheerness: Sheerness | null;
  stretch: Stretch | null;
  hasLining: boolean | null;
  materials: Material[];
  seasons: Season[];
  wishCount: number;
  wished: boolean;
};

export type StockStatus = 'SOLD_OUT' | 'LOW' | 'AVAILABLE';

export type OrderItem = { variantId: number; quantity: number };

export type CartLine = {
  id: number;
  variantId: number;
  quantity: number;
  productId: number | null;
  brandName: string | null;
  productName: string | null;
  sizeLabel: string | null;
  mainImage: string | null;
  salePrice: number | null;
  lineAmount: number | null;
  stockStatus: StockStatus | null;
  remaining: number | null;
  available: boolean;
};

export type Cart = { items: CartLine[] };

export type QuoteLine = {
  variantId: number;
  productId: number;
  brandName: string;
  productName: string;
  sizeLabel: string;
  mainImage: string | null;
  unitPrice: number;
  quantity: number;
  lineAmount: number;
  stockStatus: StockStatus;
};

export type Quote = { lines: QuoteLine[]; itemsAmount: number; shippingFee: number; totalAmount: number };

export type OrderStatus = 'PROCESSING' | 'CONFIRMED' | 'FAILED' | 'CANCELLED';
export type FailureReason = 'OUT_OF_STOCK' | 'PAYMENT_DECLINED' | 'TIMEOUT';

export type OrderLine = {
  orderLineId: number;
  variantId: number;
  productId: number;
  brandName: string;
  productName: string;
  sizeLabel: string;
  imagePath: string | null;
  unitPrice: number;
  quantity: number;
  lineAmount: number;
  cancelledQuantity: number;
  cancelRequestedQuantity: number;
  cancellableQuantity: number;
};

export type OrderDetail = {
  id: number;
  status: OrderStatus;
  failureReason: FailureReason | null;
  itemsAmount: number;
  shippingFee: number;
  totalAmount: number;
  recipient: string;
  phone: string;
  zipcode: string;
  address1: string;
  address2: string | null;
  createdAt: string;
  lines: OrderLine[];
  cancellable: boolean;
  cancellations: Cancellation[];
};

export type OrderSummary = {
  id: number;
  status: OrderStatus;
  failureReason: FailureReason | null;
  totalAmount: number;
  createdAt: string;
  firstProductName: string;
  lineCount: number;
  partiallyCancelled: boolean;
};

export type OrderPage = { items: OrderSummary[]; totalCount: number; totalPages: number; page: number };

export type CancelReason = 'CHANGED_MIND' | 'WRONG_SIZE_OR_COLOR' | 'WRONG_PRODUCT' | 'FOUND_CHEAPER' | 'OTHER';
export type CancellationStatus = 'REQUESTED' | 'APPROVED' | 'COMPLETED' | 'REJECTED' | 'WITHDRAWN';
export type CancelLine = { orderLineId: number; quantity: number };

export type Cancellation = {
  id: number;
  status: CancellationStatus;
  reasonCode: CancelReason;
  reasonDetail: string | null;
  refundAmount: number;
  shippingFeeDeducted: boolean;
  rejectReason: string | null;
  requestedAt: string;
  decidedAt: string | null;
  completedAt: string | null;
  lines: CancelLine[];
};

export type RefundQuote = { cancelItemsAmount: number; refundAmount: number; shippingFeeDeducted: boolean };

export type AdminCancellation = Omit<Cancellation, 'lines'> & {
  orderId: number;
  memberId: number;
  lines: { orderLineId: number; productName: string; sizeLabel: string; unitPrice: number; quantity: number }[];
};

export type AdminCancellationPage = { items: AdminCancellation[]; totalCount: number; totalPages: number; page: number };
