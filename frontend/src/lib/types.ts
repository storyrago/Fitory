export type FieldError = { field: string; message: string };
export type ErrorBody = { code: string; message: string; fieldErrors: FieldError[] };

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
