import Link from 'next/link';
import { categoryHref } from '@/lib/utils/format';
import { RetryButton } from '@/components/layout/retry-button';
import type { Category } from '@/types/catalog';

export function CategoryGrid({ categories, error }: { categories: Category[]; error: string | null }) {
  const roots = categories.filter((category) => !category.parentId);
  const tiles = [...roots, ...roots.flatMap((root) => categories.filter((category) => category.parentId === root.id))].slice(0, 5);
  return <section className="section" id="categories">
    <div className="section-head"><div><div className="eyebrow">Explore by collection</div><h2>Discover gemstones</h2></div></div>
    {error ? <p className="products-state" role="alert">Categories are unavailable: {error} <RetryButton /></p>
      : tiles.length ? <div className="cats">{tiles.map((category) =>
      <Link className="cat" href={categoryHref(category.slug)} key={category.id}>{category.name}</Link>)}</div>
      : <p className="empty">No categories are available yet.</p>}
  </section>;
}
