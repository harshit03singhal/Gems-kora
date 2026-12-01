import { cache } from 'react';
import { ApiError, catalogApi } from '@/lib/api/client';

export const getCategories = cache(async () => catalogApi.categories());

export const getProductBySlug = cache(async (slug: string) => catalogApi.productBySlug(slug));

export function errorMessage(error: unknown): string {
  return error instanceof Error ? error.message : 'Could not load the Gemkora catalog.';
}

export function isNotFound(error: unknown): boolean {
  return error instanceof ApiError && error.status === 404;
}
