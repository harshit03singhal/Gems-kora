export type ProductType = 'GEMSTONE' | 'JEWELLERY';
export type MediaType = 'IMAGE' | 'VIDEO' | 'CERTIFICATE';
export type MediaRole = 'PRIMARY_IMAGE' | 'GALLERY' | 'FRONT_VIEW' | 'SIDE_VIEW' | 'MACRO' | 'PRODUCT_DEMO' | 'GEMSTONE_ROTATION' | 'JEWELLERY_DEMO' | 'CERTIFICATE';

export interface ProductMedia {
  id: number;
  url: string | null;
  thumbnailUrl: string | null;
  highResolutionUrl: string | null;
  type: MediaType;
  role: MediaRole;
  altText: string | null;
  displayOrder: number;
  primary: boolean;
  mimeType: string | null;
  fileSize: number | null;
  certificateLab: string | null;
  certificateNumber: string | null;
  documentReference: string | null;
  verificationUrl: string | null;
  certificatePublic: boolean;
}

export interface ProductVariant {
  id: number;
  sku: string;
  optionName: string | null;
  optionValue: string | null;
  price: number;
  stockQuantity: number;
  reservedQuantity: number;
  soldQuantity: number;
  availableQuantity: number;
}

export interface Product {
  id: number;
  slug: string;
  name: string;
  description: string | null;
  productType: ProductType;
  status: 'ACTIVE' | 'DRAFT' | 'ARCHIVED';
  price: number;
  compareAtPrice: number | null;
  currency: string;
  shortDescription: string | null;
  sku: string | null;
  uniqueItem: boolean;
  trackInventory: boolean;
  lowStockThreshold: number;
  featured: boolean;
  gemstoneSpecies: string | null;
  variety: string | null;
  caratWeight: number | null;
  shape: string | null;
  clarity: string | null;
  cut: string | null;
  dimensions: string | null;
  color: string | null;
  origin: string | null;
  treatment: string | null;
  certificationLab: string | null;
  certificateNumber: string | null;
  material: string | null;
  jewelleryType: string | null;
  category: { slug: string; name: string } | null;
  available: boolean;
  stockQuantity: number;
  reservedQuantity: number;
  soldQuantity: number;
  availableQuantity: number;
  media: ProductMedia[];
  variants: ProductVariant[];
  createdAt: string;
}

export interface Category {
  id: number;
  slug: string;
  name: string;
  parentId: number | null;
  parentSlug: string | null;
  sortOrder: number;
  active: boolean;
}

export interface Page<T> {
  content: T[];
  number: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface ProductQuery {
  q?: string;
  category?: string;
  minPrice?: number | string;
  maxPrice?: number | string;
  shape?: string;
  color?: string;
  variety?: string;
  featured?: boolean;
  type?: ProductType;
  page?: number;
  size?: number;
  sort?: 'featured' | 'price' | 'name' | 'createdAt';
  direction?: 'asc' | 'desc';
}
