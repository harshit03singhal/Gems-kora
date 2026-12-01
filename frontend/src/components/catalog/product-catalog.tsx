'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import { catalogApi } from '@/lib/api/client';
import { ProductCard } from '@/components/catalog/product-card';
import type { Category, Page, Product, ProductQuery } from '@/types/catalog';

type SortMode = 'featured' | 'low' | 'high' | 'name';
interface Props {
  initialPage: Page<Product> | null;
  initialError: string | null;
  categories: Category[];
  initialCategory?: string;
  title?: string;
  description?: string;
}

export function ProductCatalog({ initialPage, initialError, categories, initialCategory = '', title = 'Curated gemstones', description = 'Explore unique stones and considered pieces.' }: Props) {
  const [products, setProducts] = useState(initialPage?.content ?? []);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(initialPage?.totalPages ?? 0);
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState(initialCategory);
  const [shape, setShape] = useState('');
  const [minimum, setMinimum] = useState('');
  const [maximum, setMaximum] = useState('');
  const [sort, setSort] = useState<SortMode>('featured');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(initialError);
  const firstEffect = useRef(true);

  const load = useCallback(async (signal?: AbortSignal) => {
    setLoading(true);
    setError(null);
    const sortMap: Record<SortMode, Pick<ProductQuery, 'sort' | 'direction'>> = {
      featured: { sort: 'featured', direction: 'desc' },
      low: { sort: 'price', direction: 'asc' },
      high: { sort: 'price', direction: 'desc' },
      name: { sort: 'name', direction: 'asc' },
    };
    try {
      const result = await catalogApi.products({
        q: query.trim(), category, shape, minPrice: minimum, maxPrice: maximum,
        page, size: 12, ...sortMap[sort],
      }, signal);
      setProducts(result.content);
      setTotalPages(result.totalPages);
    } catch (reason) {
      if (reason instanceof Error && reason.name === 'AbortError') return;
      setError(reason instanceof Error ? reason.message : 'Could not load products.');
    } finally {
      if (!signal?.aborted) setLoading(false);
    }
  }, [category, maximum, minimum, page, query, shape, sort]);

  useEffect(() => {
    if (firstEffect.current) {
      firstEffect.current = false;
      if (!initialError) return;
    }
    const controller = new AbortController();
    const timer = window.setTimeout(() => { void load(controller.signal); }, query ? 300 : 0);
    return () => { window.clearTimeout(timer); controller.abort(); };
  }, [load, initialError, query]);

  function updateFilter(update: () => void) {
    update();
    setPage(0);
  }

  function clearFilters() {
    setQuery(''); setCategory(''); setShape(''); setMinimum(''); setMaximum(''); setSort('featured'); setPage(0);
  }

  return <section className="section" id="shop">
    <div className="section-head">
      <div><div className="eyebrow">The collection</div><h2>{title}</h2><p>{description}</p></div>
      <button type="button" className="clear-filters" onClick={clearFilters}>Clear filters</button>
    </div>
    <div className="shop-controls" aria-label="Product filters">
      <input aria-label="Search products" value={query} onChange={(event) => updateFilter(() => setQuery(event.target.value))} placeholder="Search gemstones, shapes, SKU…" />
      <select aria-label="Category" value={category} onChange={(event) => updateFilter(() => setCategory(event.target.value))}>
        <option value="">All categories</option>
        {categories.filter((item) => !item.parentId).map((root) => <optgroup label={root.name} key={root.id}>
          <option value={root.slug}>All {root.name}</option>
          {categories.filter((item) => item.parentId === root.id).map((child) => <option value={child.slug} key={child.id}>{child.name}</option>)}
        </optgroup>)}
      </select>
      <select aria-label="Shape" value={shape} onChange={(event) => updateFilter(() => setShape(event.target.value))}>
        <option value="">All shapes</option><option>Oval</option><option>Round</option><option>Cushion</option><option>Pear</option>
      </select>
      <input aria-label="Minimum price" type="number" min="0" value={minimum} onChange={(event) => updateFilter(() => setMinimum(event.target.value))} placeholder="Min price" />
      <input aria-label="Maximum price" type="number" min="0" value={maximum} onChange={(event) => updateFilter(() => setMaximum(event.target.value))} placeholder="Max price" />
      <select aria-label="Sort products" value={sort} onChange={(event) => updateFilter(() => setSort(event.target.value as SortMode))}>
        <option value="featured">Featured</option><option value="low">Price: low to high</option><option value="high">Price: high to low</option><option value="name">Name</option>
      </select>
    </div>
    {error ? <div className="products-state" role="alert">{error}<br /><button type="button" onClick={() => void load()}>Retry</button></div>
      : loading && !products.length ? <div className="products-state" role="status">Loading the collection…</div>
      : products.length ? <div className={`products${loading ? ' is-loading' : ''}`} aria-busy={loading}>{products.map((product) => <ProductCard key={product.id} product={product} />)}</div>
      : <div className="products-state">No products match your filters.</div>}
    {!error && totalPages > 1 && <nav className="pagination" aria-label="Product pages">
      <button type="button" disabled={page <= 0 || loading} onClick={() => setPage((current) => current - 1)}>Previous</button>
      <span>Page {page + 1} of {totalPages}</span>
      <button type="button" disabled={page + 1 >= totalPages || loading} onClick={() => setPage((current) => current + 1)}>Next</button>
    </nav>}
  </section>;
}
