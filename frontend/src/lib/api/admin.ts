import type { Category, Page, Product } from '@/types/catalog';

const base = (process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8080/api').replace(/\/$/, '');
async function csrf() {
  const res = await fetch(`${base}/admin/auth/csrf`, { credentials: 'include', cache: 'no-store' });
  if (!res.ok) throw new Error('Could not obtain security token.');
  return (await res.json() as { token: string }).token;
}
export async function adminFetch<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method || 'GET').toUpperCase();
  const headers = new Headers(init.headers);
  headers.set('Accept', 'application/json');
  if (init.body && !(init.body instanceof FormData)) headers.set('Content-Type', 'application/json');
  if (!['GET', 'HEAD', 'OPTIONS'].includes(method) && !headers.has('X-XSRF-TOKEN')) headers.set('X-XSRF-TOKEN', await csrf());
  const response = await fetch(`${base}${path}`, { ...init, headers, credentials: 'include', cache: 'no-store' });
  if (!response.ok) {
    const body = await response.json().catch(() => ({})) as { message?: string; detail?: string };
    throw new Error(body.message || body.detail || `Request failed (${response.status})`);
  }
  return response.status === 204 ? undefined as T : response.json() as Promise<T>;
}

function uploadWithProgress<T>(path: string, form: FormData, onProgress?: (percent: number) => void): Promise<T> {
  return new Promise(async (resolve,reject)=>{
    try {
      const token=await csrf();const xhr=new XMLHttpRequest();xhr.open('POST',`${base}${path}`);xhr.withCredentials=true;
      xhr.setRequestHeader('Accept','application/json');xhr.setRequestHeader('X-XSRF-TOKEN',token);
      xhr.upload.onprogress=e=>{if(e.lengthComputable)onProgress?.(Math.round(e.loaded/e.total*100))};
      xhr.onerror=()=>reject(new Error('Could not connect to the backend while uploading.'));
      xhr.onload=()=>{if(xhr.status>=200&&xhr.status<300){try{resolve(JSON.parse(xhr.responseText) as T)}catch{reject(new Error('The server returned an invalid upload response.'))}}else{try{const body=JSON.parse(xhr.responseText) as {message?:string;detail?:string};reject(new Error(body.message||body.detail||`Upload failed (${xhr.status})`))}catch{reject(new Error(`Upload failed (${xhr.status})`))}}};
      xhr.send(form);
    }catch(error){reject(error)}
  });
}
export const adminApi = {
  me: () => adminFetch<{ username: string }>('/admin/auth/me'),
  login: async (username: string, password: string) => {
    const token = await csrf();
    return adminFetch<{ username: string }>('/admin/auth/login', { method: 'POST', headers: { 'X-XSRF-TOKEN': token }, body: JSON.stringify({ username, password }) });
  },
  logout: () => adminFetch<void>('/admin/auth/logout', { method: 'POST' }),
  dashboard: () => adminFetch<{ totalProducts: number; publishedProducts: number; draftProducts: number; lowStockProducts: number; outOfStockProducts: number; totalCategories: number }>('/admin/dashboard'),
  products: (query = '') => adminFetch<Page<Product>>(`/admin/products${query}`),
  product: (id: string) => adminFetch<Product>(`/admin/products/${id}`),
  saveProduct: (product: Record<string, unknown>, id?: string) => adminFetch<Product>(id ? `/products/${id}` : '/products', { method: id ? 'PUT' : 'POST', body: JSON.stringify(product) }),
  archiveProduct: (id: number) => adminFetch<void>(`/admin/products/${id}`, { method: 'DELETE' }),
  categories: () => adminFetch<Category[]>('/admin/categories'),
  saveCategory: (category: Record<string, unknown>, id?: number) => adminFetch<Category>(id ? `/admin/categories/${id}` : '/admin/categories', { method: id ? 'PUT' : 'POST', body: JSON.stringify(category) }),
  deactivateCategory: (id: number) => adminFetch<void>(`/admin/categories/${id}`, { method: 'DELETE' }),
  adjustInventory: (id: number, adjustment: number, reason: string) => adminFetch(`/admin/inventory/${id}/adjust`, { method: 'POST', body: JSON.stringify({ adjustment, reason }) }),
  adjustVariantInventory: (id:number,adjustment:number,reason:string)=>adminFetch(`/admin/inventory/variants/${id}/adjust`,{method:'POST',body:JSON.stringify({adjustment,reason})}),
  inventoryHistory: (productId:number)=>adminFetch<Array<{id:number;variantId:number|null;variantSku:string|null;quantityBefore:number;quantityAfter:number;adjustment:number;reason:string;actor:string;createdAt:string}>>(`/admin/inventory/${productId}/history`),
  mediaConfig:()=>adminFetch<{provider:'CLOUDINARY'|'LOCAL';cloudinaryConfigured:boolean;maxFileSize:number}>('/admin/media/config'),
  mediaSignature:(productId:number,metadata:Record<string,unknown>)=>adminFetch<{cloudName:string;apiKey:string;signature:string;timestamp:number;publicId:string;resourceType:string;deliveryType:string;allowedFormats:string[];maxFileSize:number}>(`/admin/products/${productId}/media/signature`,{method:'POST',body:JSON.stringify(metadata)}),
  uploadMediaToCloudinary:(signature:{cloudName:string;apiKey:string;signature:string;timestamp:number;publicId:string;resourceType:string;deliveryType:string;allowedFormats:string[]},file:File,onProgress?:(percent:number)=>void)=>new Promise<Record<string,unknown>>((resolve,reject)=>{const form=new FormData();form.set('file',file);form.set('api_key',signature.apiKey);form.set('timestamp',String(signature.timestamp));form.set('signature',signature.signature);form.set('public_id',signature.publicId);form.set('type',signature.deliveryType);form.set('overwrite','false');form.set('allowed_formats',signature.allowedFormats.join(','));const xhr=new XMLHttpRequest();xhr.open('POST',`https://api.cloudinary.com/v1_1/${encodeURIComponent(signature.cloudName)}/${signature.resourceType}/upload`);xhr.upload.onprogress=e=>{if(e.lengthComputable)onProgress?.(Math.round(e.loaded/e.total*100))};xhr.onerror=()=>reject(new Error('Could not connect to Cloudinary. Check your internet connection.'));xhr.onload=()=>{let body:Record<string,unknown>;try{body=JSON.parse(xhr.responseText) as Record<string,unknown>}catch{reject(new Error('Cloudinary returned an invalid response.'));return}if(xhr.status>=200&&xhr.status<300)resolve(body);else reject(new Error(typeof body.error==='object'&&body.error&&'message'in body.error?(body.error as {message:string}).message:`Cloudinary upload failed (${xhr.status}).`))};xhr.send(form)}),
  registerMedia:(id:number,data:{publicId:string;displayOrder:number;metadata:Record<string,unknown>})=>adminFetch<Product>(`/admin/products/${id}/media/register`,{method:'POST',body:JSON.stringify(data)}),
  uploadMedia:(id:number,form:FormData,onProgress?:(percent:number)=>void)=>uploadWithProgress<Product>(`/admin/products/${id}/media/upload`,form,onProgress),
  removeMedia:(id:number,mediaId:number)=>adminFetch<Product>(`/admin/products/${id}/media/item/${mediaId}`,{method:'DELETE'}),
  setPrimaryMedia:(productId:number,mediaId:number)=>adminFetch<Product>(`/admin/products/${productId}/media/${mediaId}/primary`,{method:'PUT'}),
  reorderMedia:(productId:number,mediaIds:number[])=>adminFetch<Product>(`/admin/products/${productId}/media/order`,{method:'PUT',body:JSON.stringify({mediaIds})}),
  mediaAccess:(productId:number,mediaId:number)=>adminFetch<{url:string}>(`/admin/products/${productId}/media/${mediaId}/access`),
  saveVariants: (id:number,variants:Array<{id?:number;sku:string;optionName:string;optionValue:string;price:number;stockQuantity?:number}>)=>adminFetch<Product>(`/admin/products/${id}/variants`,{method:'PUT',body:JSON.stringify(variants.map(({id,sku,optionName,optionValue,price})=>({id,sku,optionName,optionValue,price})))}),
};
