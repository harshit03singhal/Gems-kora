'use client';

import Link from 'next/link';
import { useStorefront } from '@/features/cart/storefront-provider';

export function Header() {
  const { cart, wishlist, openDrawer } = useStorefront();
  const cartCount = cart.reduce((total, line) => total + line.quantity, 0);

  return <header className="site-header">
    <div className="top">COMPLIMENTARY SHIPPING ON SELECT ORDERS · GEMSTONE DISCOVERY, REDEFINED</div>
    <div className="nav">
      <Link className="logo" href="/">Gemkora<small>THE ART OF NATURAL GEMSTONES</small></Link>
      <nav className="links" aria-label="Main navigation">
        <Link href="/#shop">SHOP ALL</Link><Link href="/#categories">GEMSTONES</Link><Link href="/#story">OUR STORY</Link>
      </nav>
      <div className="actions">
        <button type="button" onClick={() => openDrawer('wishlist')} aria-label={`Open wishlist, ${wishlist.length} saved items`}>♡ <span>{wishlist.length}</span></button>
        <button type="button" onClick={() => openDrawer('cart')}>Bag (<span>{cartCount}</span>)</button>
      </div>
    </div>
  </header>;
}
