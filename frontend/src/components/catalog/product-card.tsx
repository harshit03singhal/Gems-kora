'use client';

import Link from 'next/link';
import { useState } from 'react';
import { useStorefront } from '@/features/cart/storefront-provider';
import { formatPrice } from '@/lib/utils/format';
import type { Product } from '@/types/catalog';

export function ProductCard({ product }: { product: Product }) {
  const { wishlist, toggleWishlist, addToCart } = useStorefront();
  const [message, setMessage] = useState<string | null>(null);
  const image = product.media.find((item) => item.type === 'IMAGE');
  const availableVariant = product.variants.find((variant) => !product.trackInventory || variant.availableQuantity > 0);
  const weight = product.caratWeight ? `${product.caratWeight} ct` : product.jewelleryType || 'Gemstone';

  function add() {
    const error = addToCart(product, availableVariant?.id ?? null);
    setMessage(error);
  }

  return <article className="card">
    <div className="stone">
      <Link className="stone-link" href={`/products/${encodeURIComponent(product.slug)}`} aria-label={`View ${product.name}`}>
        {image?.url ? <img src={image.thumbnailUrl||image.url} alt={image.altText || product.name} loading="lazy" /> : <span className="stone-placeholder" aria-hidden="true" />}
      </Link>
      <Link className="badge" href={product.category ? `/categories/${encodeURIComponent(product.category.slug)}` : '#shop'}>
        {product.category?.name || product.variety || product.productType}
      </Link>
      <button className="wish" type="button" onClick={() => toggleWishlist(product)} aria-label={wishlist.includes(product.id) ? 'Remove from wishlist' : 'Add to wishlist'}>
        {wishlist.includes(product.id) ? '♥' : '♡'}
      </button>
    </div>
    <div className="card-info">
      <h3><Link href={`/products/${encodeURIComponent(product.slug)}`}>{product.name}</Link></h3>
      <div className="meta">{weight}{product.shape ? ` · ${product.shape}` : ''}{product.sku ? ` · ${product.sku}` : ''}</div>
      <div className="price">{formatPrice(availableVariant?.price ?? product.price, product.currency)}</div>
      {product.trackInventory&&<p className="stock-status">{product.available?(product.availableQuantity<=product.lowStockThreshold?'Low stock':'In stock'):'Out of stock'}</p>}
      <button className="add" type="button" onClick={add} disabled={!product.available}>
        {product.available ? 'Add to bag' : 'Sold out'}
      </button>
      {message && <p className="inline-error" role="alert">{message}</p>}
    </div>
  </article>;
}
