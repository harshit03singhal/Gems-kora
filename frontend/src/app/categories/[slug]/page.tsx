import type { Metadata } from 'next';
import { notFound } from 'next/navigation';
import { ProductCatalog } from '@/components/catalog/product-catalog';
import { RetryButton } from '@/components/layout/retry-button';
import { catalogApi } from '@/lib/api/client';
import { errorMessage, getCategories } from '@/lib/api/server-catalog';
import type { Category } from '@/types/catalog';

export const dynamic = 'force-dynamic';

type RouteProps = { params: Promise<{ slug: string }> };

async function findCategory(slug: string): Promise<Category | undefined> {
  const categories = await getCategories();
  return categories.find((category) => category.slug === slug);
}

export async function generateMetadata({ params }: RouteProps): Promise<Metadata> {
  const { slug } = await params;
  try {
    const category = await findCategory(slug);
    return category
      ? { title: category.name, description: `Explore ${category.name} gemstones and gemstone jewellery at Gemkora.` }
      : { title: 'Category not found' };
  } catch {
    return { title: 'Gemkora collection' };
  }
}

export default async function CategoryPage({ params }: RouteProps) {
  const { slug } = await params;
  const [categoryResult, productResult] = await Promise.allSettled([
    findCategory(slug),
    catalogApi.products({ category: slug, page: 0, size: 12, sort: 'featured', direction: 'desc' }),
  ]);
  if (categoryResult.status === 'fulfilled' && !categoryResult.value) notFound();
  const category = categoryResult.status === 'fulfilled' ? categoryResult.value : undefined;
  const error = productResult.status === 'rejected' ? errorMessage(productResult.reason)
    : categoryResult.status === 'rejected' ? errorMessage(categoryResult.reason) : null;
  const productPage = productResult.status === 'fulfilled' ? productResult.value : null;
  const categories = categoryResult.status === 'fulfilled' ? await getCategories().catch(() => [] as Category[]) : [];

  return <>
    <section className="collection-hero"><div className="eyebrow">Explore by collection</div><h1>{category?.name || 'Gemstone collection'}</h1>
      {category?.parentSlug && <p>Part of <a href={`/categories/${encodeURIComponent(category.parentSlug)}`}>{category.parentSlug.replaceAll('-', ' ')}</a></p>}
    </section>
    {error && !productPage ? <div className="products-state" role="alert">{error}<br /><RetryButton /></div>
      : <ProductCatalog initialPage={productPage} initialError={error} categories={categories} initialCategory={slug}
        title={category?.name || 'Collection'} description={`Discover available ${category?.name?.toLowerCase() || 'gemstone'} pieces.`} />}
  </>;
}
