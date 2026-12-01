'use client';

import Link from 'next/link';
import { useState } from 'react';
import { useStorefront } from '@/features/cart/storefront-provider';
import { formatPrice } from '@/lib/utils/format';
import { inventoryApi } from '@/lib/api/client';

export function CartDrawer() {
  const { cart, wishlist, products, drawer, drawerError, addToCart, setQuantity, removeWishlist, openDrawer, closeDrawer } = useStorefront();
  const [actionError, setActionError] = useState<string | null>(null);
  const [reservationKeys, setReservationKeys] = useState<Record<string,string>>({});
  const [reservationMessage, setReservationMessage] = useState<string | null>(null);
  if (!drawer) return null;
  const isCart = drawer === 'cart';
  const rows = isCart ? cart.map((line) => ({ id: line.id, line, product: products[line.id] || line.product }))
    : wishlist.map((id) => ({ id, line: null, product: products[id] }));
  const subtotals = cart.reduce<Record<string, number>>((sum, line) => {
    const product = products[line.id] || line.product;
    const variant = product?.variants.find((item) => item.id === line.variantId);
    const currency = product?.currency || 'INR';
    sum[currency] = (sum[currency] || 0) + (variant?.price ?? product?.price ?? 0) * line.quantity;
    return sum;
  }, {});

  async function reserveCart() {
    setActionError(null); setReservationMessage(null);
    try {
      const ids: string[] = [];
      const nextKeys = { ...reservationKeys };
      for (const line of cart) {
        const key = `${line.id}:${line.variantId ?? 'base'}`;
        nextKeys[key] ||= crypto.randomUUID();
        setReservationKeys({ ...nextKeys });
        const response = await inventoryApi.reserve(line.id, line.variantId, line.quantity, nextKeys[key]);
        if (response.status !== 'ACTIVE') throw new Error('This reservation has expired or is no longer active. Refresh your bag and try again.');
        ids.push(response.id);
      }
      setReservationKeys(nextKeys);
      setReservationMessage(`Stock held for 15 minutes (${ids.length} ${ids.length === 1 ? 'item' : 'items'}). This does not place an order or take payment.`);
    } catch (error) {
      setActionError(error instanceof Error ? error.message : 'Could not reserve stock. Please refresh your bag and try again.');
    }
  }

  return <div className="drawer-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) closeDrawer(); }}>
    <aside className="drawer open" role="dialog" aria-modal="true" aria-labelledby="drawer-title">
      <button className="close" type="button" onClick={closeDrawer} aria-label="Close drawer">×</button>
      <h2 id="drawer-title">{isCart ? 'Your bag' : 'Your wishlist'}</h2>
      {drawerError && <div className="inline-error" role="alert">{drawerError}<br /><button type="button" onClick={() => openDrawer(drawer)}>Retry</button></div>}
      {actionError && <p className="inline-error" role="alert">{actionError}</p>}
      {!rows.length ? <div className="empty">Your {isCart ? 'bag is empty' : 'wishlist is empty'}.</div> : <>
        {rows.map(({ id, line, product }) => {
          if (!product) return <div className="cartrow" key={id}><span>Saved product #{id} could not be loaded.</span></div>;
          const variant = line ? product.variants.find((item) => item.id === line.variantId) : undefined;
          const price = variant?.price ?? product.price;
          const max = product.trackInventory ? (variant?.availableQuantity ?? product.availableQuantity) : Number.MAX_SAFE_INTEGER;
          return <div className="cartrow" key={`${id}-${variant?.id ?? 'base'}`}>
            <div>
              <Link href={`/products/${encodeURIComponent(product.slug)}`} onClick={closeDrawer}><strong>{product.name}</strong></Link>
              <p className="meta">{formatPrice(price, product.currency)}{variant ? ` · ${variant.optionValue || variant.sku}` : ''}{line ? ` · Qty ${line.quantity}` : ''}</p>
              {line ? <div className="quantity-controls">
                <button type="button" aria-label={`Remove one ${product.name}`} onClick={() => setActionError(setQuantity(id, line.variantId, line.quantity - 1))}>−</button>
                <span>{line.quantity}</span>
                <button type="button" aria-label={`Add one ${product.name}`} disabled={line.quantity >= max} onClick={() => setActionError(setQuantity(id, line.variantId, line.quantity + 1))}>+</button>
              </div> : <div className="wishlist-actions">
                <button type="button" disabled={!product.available} onClick={() => {
                  const firstVariant = product.variants.find((item) => item.availableQuantity > 0);
                  const error = addToCart(product, firstVariant?.id ?? null);
                  if (error) setActionError(error); else setActionError(null);
                }}>Add to bag</button>
                <button type="button" onClick={() => removeWishlist(id)}>Remove</button>
              </div>}
              {line && line.quantity > max && <p className="inline-error">Quantity exceeds current stock. Reduce it to continue.</p>}
            </div>
            <strong>{formatPrice(price * (line?.quantity ?? 1), product.currency)}</strong>
          </div>;
        })}
        {isCart && <>{Object.entries(subtotals).map(([currency,total])=><h3 key={currency}>Total ({currency}): {formatPrice(total,currency)}</h3>)}{reservationMessage&&<p className="admin-success" role="status">{reservationMessage}</p>}<button className="primary" type="button" disabled={!cart.length} onClick={()=>void reserveCart()}>Reserve stock for 15 minutes</button><p className="note">A reservation holds available stock temporarily. Checkout and payment are not connected yet.</p></>}
      </>}
    </aside>
  </div>;
}
