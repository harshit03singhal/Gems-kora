export function formatPrice(value: number, currency = 'INR'): string {
  const locale = currency === 'INR' ? 'en-IN' : 'en';
  return new Intl.NumberFormat(locale, {
    style: 'currency',
    currency,
    maximumFractionDigits: currency === 'INR' ? 0 : 2,
  }).format(Number(value || 0));
}

export function categoryHref(slug: string): string {
  return `/categories/${encodeURIComponent(slug)}`;
}
