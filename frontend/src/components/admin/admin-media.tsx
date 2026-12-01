'use client';
import {useEffect,useState} from 'react';
import {adminApi} from '@/lib/api/admin';
import {ProductMediaManager} from '@/components/admin/product-media-manager';
import type {Product} from '@/types/catalog';

export function AdminMedia(){
 const [products,setProducts]=useState<Product[]>([]),[productId,setProductId]=useState(''),[error,setError]=useState(''),[loading,setLoading]=useState(true);
 useEffect(()=>{adminApi.products('?size=100').then(page=>{setProducts(page.content);if(page.content.length)setProductId(String(page.content[0].id))}).catch(e=>setError(e instanceof Error?e.message:'Could not load products')).finally(()=>setLoading(false))},[]);
 const selected=products.find(p=>p.id===Number(productId));
 return <><div className="admin-page-heading"><div><span className="eyebrow">PRODUCT ASSETS</span><h1>Media library</h1><p>Manage product images, videos and certificate documents.</p></div></div>{error&&<p className="admin-error">{error}</p>}
  {loading?<p>Loading products…</p>:products.length?<><label className="media-product-select">Product<select value={productId} onChange={e=>setProductId(e.target.value)}>{products.map(p=><option key={p.id} value={p.id}>{p.name}</option>)}</select></label>{selected&&<ProductMediaManager product={selected} onProductChange={updated=>setProducts(current=>current.map(p=>p.id===updated.id?updated:p))}/>}</>:<div className="admin-panel"><p>Create a product before attaching media.</p></div>}
 </>;
}
