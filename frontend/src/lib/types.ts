export type FieldError = { field: string; message: string };
export type ErrorBody = { code: string; message: string; fieldErrors: FieldError[]; detail?: unknown };

export type Member = { id: number; email: string; name: string; phone: string; createdAt: string };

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

export type ProductList = { items: ProductSummary[]; totalCount: number; totalPages: number; page: number };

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

export type OrderStatus = 'PROCESSING' | 'CONFIRMED' | 'FAILED';
export type FailureReason = 'OUT_OF_STOCK' | 'PAYMENT_DECLINED' | 'TIMEOUT';

export type OrderLine = {
  variantId: number;
  productId: number;
  brandName: string;
  productName: string;
  sizeLabel: string;
  imagePath: string | null;
  unitPrice: number;
  quantity: number;
  lineAmount: number;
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
};

export type OrderSummary = {
  id: number;
  status: OrderStatus;
  failureReason: FailureReason | null;
  totalAmount: number;
  createdAt: string;
  firstProductName: string;
  lineCount: number;
};

export type OrderPage = { items: OrderSummary[]; totalCount: number; totalPages: number; page: number };
