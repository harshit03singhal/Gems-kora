'use client';

import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { catalogApi } from '@/lib/api/client';
import type { Product } from '@/types/catalog';

export interface CartLine {
  id: number;
  variantId: number | null;
  quantity: number;
  product?: Product;
}

type DrawerType = 'cart' | 'wishlist' | null;
interface StorefrontContextValue {
  cart: CartLine[];
  wishlist: number[];
  products: Record<number, Product>;
  drawer: DrawerType;
  drawerError: string | null;
  addToCart(product: Product, variantId?: number | null): string | null;
  setQuantity(id: number, variantId: number | null, quantity: number): string | null;
  toggleWishlist(product: Product): void;
  removeWishlist(id: number): void;
  openDrawer(type: Exclude<DrawerType, null>): void;
  closeDrawer(): void;
}

const StorefrontContext = createContext<StorefrontContextValue | null>(null);

function readArray(key: string): unknown[] {
  try {
    const value: unknown = JSON.parse(localStorage.getItem(key) || '[]');
    return Array.isArray(value) ? value : [];
  } catch {
    return [];
  }
}

export function StorefrontProvider({ children }: { children: ReactNode }) {
  const [cart, setCart] = useState<CartLine[]>([]);
  const [wishlist, setWishlist] = useState<number[]>([]);
  const [products, setProducts] = useState<Record<number, Product>>({});
  const [drawer, setDrawer] = useState<DrawerType>(null);
  const [drawerError, setDrawerError] = useState<string | null>(null);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    const savedCart = readArray('gq-cart').flatMap((value): CartLine[] => {
      if (!value || typeof value !== 'object') return [];
      const item = value as { id?: unknown; qty?: unknown; quantity?: unknown; variantId?: unknown; product?: unknown };
      if (typeof item.id !== 'number') return [];
      const quantity = typeof item.quantity === 'number' ? item.quantity : item.qty;
      if (typeof quantity !== 'number' || quantity < 1) return [];
      return [{ id: item.id, variantId: typeof item.variantId === 'number' ? item.variantId : null,
        quantity, product: item.product as Product | undefined }];
    });
    const savedWishlist = [...new Set(readArray('gq-wishlist').filter((id): id is number => typeof id === 'number'))];
    setCart(savedCart);
    setWishlist(savedWishlist);
    setReady(true);

    const productIds = [...new Set([...savedCart.map((line) => line.id), ...savedWishlist])];
    Promise.all(productIds.map(async (id) => {
      try {
        const product = await catalogApi.productById(id);
        setProducts((current) => ({ ...current, [id]: product }));
        setCart((current) => current.map((line) => line.id === id ? { ...line, product } : line));
      } catch { /* Saved IDs remain in storage and can be retried when the drawer opens. */ }
    })).catch(() => undefined);
  }, []);

  useEffect(() => {
    if (!ready) return;
    try {
      localStorage.setItem('gq-cart', JSON.stringify(cart));
      localStorage.setItem('gq-wishlist', JSON.stringify(wishlist));
    } catch { /* Storage may be unavailable in private browsing. */ }
  }, [cart, wishlist, ready]);

  const addToCart = useCallback((product: Product, variantId: number | null = null) => {
    const variant = product.variants.find((item) => item.id === variantId);
    const available = product.trackInventory ? (variant?.availableQuantity ?? product.availableQuantity) : Number.MAX_SAFE_INTEGER;
    if (!product.available || available < 1) return 'This item is currently out of stock.';
    const line = cart.find((item) => item.id === product.id && item.variantId === variantId);
    if (line && line.quantity >= available) return 'The requested quantity exceeds available stock.';
    setCart((current) => {
      const existing = current.find((item) => item.id === product.id && item.variantId === variantId);
      return existing
        ? current.map((item) => item === existing ? { ...item, quantity: item.quantity + 1, product } : item)
        : [...current, { id: product.id, variantId, quantity: 1, product }];
    });
    setProducts((current) => ({ ...current, [product.id]: product }));
    setDrawerError(null);
    setDrawer('cart');
    return null;
  }, [cart]);

  const setQuantity = useCallback((id: number, variantId: number | null, quantity: number) => {
    const line = cart.find((item) => item.id === id && item.variantId === variantId);
    if (!line) return null;
    if (quantity <= 0) {
      setCart((current) => current.filter((item) => item !== line));
      return null;
    }
    const variant = line.product?.variants.find((item) => item.id === variantId);
    const available = line.product?.trackInventory === false ? Number.MAX_SAFE_INTEGER : (variant?.availableQuantity ?? line.product?.availableQuantity ?? 0);
    if (quantity > available) return 'The requested quantity exceeds available stock.';
    setCart((current) => current.map((item) => item === line ? { ...item, quantity } : item));
    return null;
  }, [cart]);

  const toggleWishlist = useCallback((product: Product) => {
    setProducts((current) => ({ ...current, [product.id]: product }));
    setWishlist((current) => current.includes(product.id)
      ? current.filter((id) => id !== product.id)
      : [...current, product.id]);
  }, []);

  const removeWishlist = useCallback((id: number) => {
    setWishlist((current) => current.filter((item) => item !== id));
  }, []);

  const openDrawer = useCallback((type: Exclude<DrawerType, null>) => {
    setDrawer(type);
    setDrawerError(null);
    const ids = type === 'cart' ? cart.map((line) => line.id) : wishlist;
    Promise.all([...new Set(ids)].map(async (id) => {
      try {
        const product = await catalogApi.productById(id);
        setProducts((current) => ({ ...current, [id]: product }));
        setCart((current) => current.map((line) => line.id === id ? { ...line, product } : line));
      } catch (error) {
        setDrawerError(error instanceof Error ? error.message : 'Could not refresh saved products.');
      }
    })).catch(() => undefined);
  }, [cart, wishlist]);

  const value = useMemo(() => ({ cart, wishlist, products, drawer, drawerError, addToCart, setQuantity,
    toggleWishlist, removeWishlist, openDrawer, closeDrawer: () => setDrawer(null) }),
  [cart, wishlist, products, drawer, drawerError, addToCart, setQuantity, toggleWishlist, removeWishlist, openDrawer]);

  return <StorefrontContext.Provider value={value}>{children}</StorefrontContext.Provider>;
}

export function useStorefront() {
  const value = useContext(StorefrontContext);
  if (!value) throw new Error('useStorefront must be used inside StorefrontProvider');
  return value;
}
