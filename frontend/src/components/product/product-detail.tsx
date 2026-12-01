'use client';

import { useState } from 'react';
import { useStorefront } from '@/features/cart/storefront-provider';
import { formatPrice } from '@/lib/utils/format';
import type { Product } from '@/types/catalog';

export function ProductDetail({ product }: { product: Product }) {
  const { addToCart, wishlist, toggleWishlist } = useStorefront();
  const firstVariant = product.variants.find((variant) => !product.trackInventory || variant.availableQuantity > 0);
  const [variantId, setVariantId] = useState<number | null>(firstVariant?.id ?? null);
  const [imageUrl, setImageUrl] = useState(product.media.find((item) => item.type === 'IMAGE' && item.primary)?.url || product.media.find((item) => item.type === 'IMAGE')?.url || '');
  const [zoomOpen, setZoomOpen] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const variant = product.variants.find((item) => item.id === variantId);
  const available = product.trackInventory ? (variant ? variant.availableQuantity > 0 : product.available) : true;
  const selectedAvailable = variant?.availableQuantity ?? product.availableQuantity;
  const stockLabel = !available ? 'Out of stock' : !product.trackInventory ? 'In stock' : selectedAvailable <= product.lowStockThreshold ? `Low stock · ${selectedAvailable} left` : `In stock · ${selectedAvailable} available`;
  const images = product.media.filter((item) => item.type === 'IMAGE');
  const videos = product.media.filter((item) => item.type === 'VIDEO');
  const certificates = product.media.filter((item) => item.type === 'CERTIFICATE');

  function add(buyNow = false) {
    const result = addToCart(product, variantId);
    setError(result || (buyNow ? 'Buy now is not available yet; this item was added to your bag.' : null));
  }

  return <section className="section product-detail">
    <div className="product-gallery">
      <button className="detail-image" type="button" onClick={() => imageUrl&&setZoomOpen(true)} aria-label="Open full-size product image">
        {imageUrl ? <img src={images.find((item) => item.url === imageUrl)?.highResolutionUrl || imageUrl} alt={images.find((item) => item.url === imageUrl)?.altText || product.name} /> : <span>Image not available</span>}
        {imageUrl&&<span className="image-zoom-hint">Click to enlarge</span>}
      </button>
      <div className="detail-media">
        {images.map((image) => <button type="button" key={image.id} className={image.url===imageUrl?'selected':''} onClick={() => image.url&&setImageUrl(image.url)} aria-label={`Show ${image.altText || product.name}`}>
          <img src={image.thumbnailUrl||image.url||''} alt={image.altText || product.name} />
        </button>)}
        {videos.filter((video):video is typeof video&{url:string}=>!!video.url).map((video) => <video controls key={video.id} src={video.url} aria-label={video.altText || `${product.name} video`} preload="metadata" />)}
      </div>
    </div>
    <div className="product-description">
      <div className="eyebrow">{product.category?.name || product.productType}</div>
      <h1>{product.name}</h1>
      <div className="price">{formatPrice(variant?.price ?? product.price, product.currency)}</div>
      {product.description && <p>{product.description}</p>}
      <dl className="detail-specs">
        <div><dt>Species</dt><dd>{product.gemstoneSpecies || '—'}</dd></div>
        <div><dt>Variety</dt><dd>{product.variety || '—'}</dd></div>
        <div><dt>Weight</dt><dd>{product.caratWeight ? `${product.caratWeight} ct` : '—'}</dd></div>
        <div><dt>Shape</dt><dd>{product.shape || '—'}</dd></div>
        {product.cut&&<div><dt>Cut</dt><dd>{product.cut}</dd></div>}
        {product.clarity&&<div><dt>Clarity</dt><dd>{product.clarity}</dd></div>}
        {product.dimensions&&<div><dt>Dimensions</dt><dd>{product.dimensions}</dd></div>}
        <div><dt>Color</dt><dd>{product.color || '—'}</dd></div>
        <div><dt>Origin</dt><dd>{product.origin || '—'}</dd></div>
        <div><dt>Treatment</dt><dd>{product.treatment || '—'}</dd></div>
        <div><dt>Certificate</dt><dd>{product.certificateNumber ? `${product.certificationLab || 'Certificate'} · ${product.certificateNumber}` : 'No certificate details available'}</dd></div>
      </dl>
      {certificates.filter(certificate=>certificate.certificatePublic).map((certificate) => <p className="certificate-info" key={certificate.id}>
        <span>{certificate.certificateLab||'Certificate'}{certificate.certificateNumber?` · ${certificate.certificateNumber}`:''}{certificate.documentReference?` · ${certificate.documentReference}`:''}</span>
        {certificate.verificationUrl&&<a href={certificate.verificationUrl} target="_blank" rel="noreferrer">Verify certificate</a>}
      </p>)}
      {product.variants.length > 0 && <label className="variant-select">Options
        <select value={variantId ?? ''} onChange={(event) => setVariantId(event.target.value ? Number(event.target.value) : null)}>
          {product.variants.map((item) => <option key={item.id} value={item.id} disabled={product.trackInventory && item.availableQuantity < 1}>
            {item.optionName || 'Option'}: {item.optionValue || item.sku} · {formatPrice(item.price, product.currency)} · {item.availableQuantity} available
          </option>)}
        </select>
      </label>}
      <p className="stock-status">{stockLabel}</p>
      <div className="product-actions">
        <button className="add" type="button" onClick={() => add()} disabled={!available}>Add to bag</button>
        <button className="primary" type="button" onClick={() => add(true)} disabled={!available}>Buy now</button>
        <button className="secondary" type="button" onClick={() => toggleWishlist(product)}>
          {wishlist.includes(product.id) ? '♥ Saved' : '♡ Save to wishlist'}
        </button>
      </div>
      {error && <p className="inline-error" role="status">{error}</p>}
    </div>
    {zoomOpen&&imageUrl&&<div className="image-lightbox" role="dialog" aria-modal="true" aria-label={`${product.name} full-size image`} onMouseDown={event=>{if(event.target===event.currentTarget)setZoomOpen(false)}}>
      <button type="button" className="image-lightbox-close" onClick={()=>setZoomOpen(false)} aria-label="Close full-size image">×</button>
      <img src={images.find((item)=>item.url===imageUrl)?.highResolutionUrl||imageUrl} alt={images.find((item)=>item.url===imageUrl)?.altText||product.name}/>
    </div>}
  </section>;
}
