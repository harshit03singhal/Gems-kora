import type { Metadata } from 'next';
import { CategoryGrid } from '@/components/catalog/category-grid';
import { ProductCatalog } from '@/components/catalog/product-catalog';
import { catalogApi } from '@/lib/api/client';
import { errorMessage } from '@/lib/api/server-catalog';
import type { Category, Page, Product } from '@/types/catalog';

export const metadata: Metadata = { title: 'Natural Gemstones and Gemstone Jewellery' };
export const dynamic = 'force-dynamic';

export default async function HomePage() {
  const [productResult, categoryResult] = await Promise.allSettled([
    catalogApi.products({ page: 0, size: 12, sort: 'featured', direction: 'desc' }),
    catalogApi.categories(),
  ]);
  const products = productResult.status === 'fulfilled' ? productResult.value as Page<Product> : null;
  const categories = categoryResult.status === 'fulfilled' ? categoryResult.value as Category[] : [];
  const productError = productResult.status === 'rejected' ? errorMessage(productResult.reason) : null;
  const categoryError = categoryResult.status === 'rejected' ? errorMessage(categoryResult.reason) : null;

  return <>
    <section className="hero"><div className="hero-inner">
      <div className="eyebrow">A collection of nature&apos;s finest</div>
      <h1>Find the stone that speaks to you.</h1>
      <p>Explore thoughtfully curated gemstones and gemstone jewellery. Discover the character, color and story behind every piece.</p>
      <a className="primary" href="#shop">Explore the collection</a>
    </div></section>
    <CategoryGrid categories={categories} error={categoryError} />
    <ProductCatalog initialPage={products} initialError={productError} categories={categories} />
    <section className="section" id="story"><div className="story-panel">
      <div className="eyebrow">Our philosophy</div>
      <h2>Every gemstone is a world of its own.</h2>
      <p>Gemkora celebrates the natural individuality of gemstones — their color, character and craftsmanship. Discover a stone that feels distinctly yours.</p>
    </div></section>
  </>;
}
