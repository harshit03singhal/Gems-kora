import type { Category, Page, Product, ProductQuery } from '@/types/catalog';

export class ApiError extends Error {
  constructor(message: string, readonly status = 0) {
    super(message);
    this.name = 'ApiError';
  }
}

function getApiBaseUrl(): string {
  const base = typeof window === 'undefined'
    ? process.env.API_BASE_URL ?? process.env.NEXT_PUBLIC_API_BASE_URL
    : process.env.NEXT_PUBLIC_API_BASE_URL;
  return (base || 'http://localhost:8080/api').replace(/\/$/, '');
}

async function getJson<T>(path: string, signal?: AbortSignal): Promise<T> {
  const base = getApiBaseUrl();
  let response: Response;
  try {
    response = await fetch(`${base}${path}`, {
      headers: { Accept: 'application/json' },
      cache: 'no-store',
      signal,
    });
  } catch (cause) {
    if (cause instanceof DOMException && cause.name === 'AbortError') throw cause;
    throw new ApiError(`Could not connect to Gemkora at ${base}. Check that the backend is running.`);
  }

  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    try {
      const body = await response.json() as { message?: string; detail?: string };
      message = body.message || body.detail || message;
    } catch { /* Use the HTTP status message when the response has no JSON body. */ }
    throw new ApiError(message, response.status);
  }
  return response.json() as Promise<T>;
}

function toQuery(params: ProductQuery): string {
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== '') search.set(key, String(value));
  }
  return search.toString();
}

export const catalogApi = {
  products(params: ProductQuery = {}, signal?: AbortSignal) {
    const query = toQuery(params);
    return getJson<Page<Product>>(`/products${query ? `?${query}` : ''}`, signal);
  },
  productById(id: number, signal?: AbortSignal) {
    return getJson<Product>(`/products/${encodeURIComponent(id)}`, signal);
  },
  productBySlug(slug: string, signal?: AbortSignal) {
    return getJson<Product>(`/products/slug/${encodeURIComponent(slug)}`, signal);
  },
  categories(signal?: AbortSignal) {
    return getJson<Category[]>('/categories', signal);
  },
};

export const inventoryApi = {
  async reserve(productId: number, variantId: number | null, quantity: number, idempotencyKey: string) {
    const base = getApiBaseUrl();
    const csrfResponse = await fetch(`${base}/admin/auth/csrf`, { credentials: 'include', cache: 'no-store' });
    if (!csrfResponse.ok) throw new ApiError('Could not start a secure stock reservation.', csrfResponse.status);
    const { token } = await csrfResponse.json() as { token: string };
    let response: Response;
    try {
      response = await fetch(`${base}/inventory/reservations`, {
        method: 'POST', credentials: 'include', cache: 'no-store',
        headers: { Accept: 'application/json', 'Content-Type': 'application/json', 'X-XSRF-TOKEN': token },
        body: JSON.stringify({ productId, variantId, quantity, idempotencyKey }),
      });
    } catch { throw new ApiError(`Could not connect to Gemkora at ${base}. Check that the backend is running.`); }
    if (!response.ok) {
      const body = await response.json().catch(() => ({})) as { message?: string; detail?: string };
      throw new ApiError(body.message || body.detail || `Stock reservation failed (${response.status})`, response.status);
    }
    return response.json() as Promise<{ id: string; status: string; quantity: number; expiresAt: string }>;
  },
};
