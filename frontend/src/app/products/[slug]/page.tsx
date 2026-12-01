import type { Metadata } from 'next';
import { notFound } from 'next/navigation';
import { ProductDetail } from '@/components/product/product-detail';
import { RetryButton } from '@/components/layout/retry-button';
import { errorMessage, getProductBySlug, isNotFound } from '@/lib/api/server-catalog';

export const dynamic = 'force-dynamic';

type RouteProps = { params: Promise<{ slug: string }> };

export async function generateMetadata({ params }: RouteProps): Promise<Metadata> {
  const { slug } = await params;
  try {
    const product = await getProductBySlug(slug);
    return {
      title: product.name,
      description: product.description || `Discover ${product.name} at Gemkora.`,
      openGraph: { title: product.name, description: product.description || `Discover ${product.name} at Gemkora.` },
    };
  } catch (error) {
    if (isNotFound(error)) notFound();
    return { title: 'Gemstone details' };
  }
}

export default async function ProductPage({ params }: RouteProps) {
  const { slug } = await params;
  try {
    const product = await getProductBySlug(slug);
    return <ProductDetail product={product} />;
  } catch (error) {
    if (isNotFound(error)) notFound();
    return <div className="products-state page-error" role="alert">{errorMessage(error)}<br /><RetryButton /></div>;
  }
}
