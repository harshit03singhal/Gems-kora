import type { Metadata } from 'next';
import type { ReactNode } from 'react';
import { CartDrawer } from '@/features/cart/cart-drawer';
import { StorefrontProvider } from '@/features/cart/storefront-provider';
import { Footer } from '@/components/layout/footer';
import { Header } from '@/components/layout/header';
import './globals.css';

export const metadata: Metadata = {
  title: { default: 'Gemkora | Natural Gemstones', template: '%s | Gemkora' },
  description: 'Explore thoughtfully curated natural gemstones and gemstone jewellery at Gemkora.',
};

export default function RootLayout({ children }: Readonly<{ children: ReactNode }>) {
  return <html lang="en"><body>
    <StorefrontProvider>
      <Header />
      <main>{children}</main>
      <Footer />
      <CartDrawer />
    </StorefrontProvider>
  </body></html>;
}
