import Link from 'next/link';

export default function NotFound() {
  return <section className="products-state page-error"><h1>Collection not found</h1><p>This product or category is not available.</p><Link href="/">Return to Gemkora</Link></section>;
}
