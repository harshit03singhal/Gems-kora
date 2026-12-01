'use client';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useEffect, useState, type FormEvent } from 'react';
import { adminApi } from '@/lib/api/admin';
import type { Category, Product } from '@/types/catalog';
import { ProductMediaManager } from '@/components/admin/product-media-manager';

export function AdminProductEditor({ id }: { id?: string }) {
  const router=useRouter();
  const [categories,setCategories]=useState<Category[]>([]);
  const [product,setProduct]=useState<Product|null>(null);
  const [error,setError]=useState('');
  const [busy,setBusy]=useState(false);
  useEffect(()=>{
    adminApi.categories().then(setCategories).catch(e=>setError(e.message));
    if(id)adminApi.product(id).then(setProduct).catch(e=>setError(e.message));
  },[id]);
  async function submit(e:FormEvent<HTMLFormElement>){
    e.preventDefault();setBusy(true);setError('');
    const f=new FormData(e.currentTarget);
    const val=(k:string)=>String(f.get(k)||'').trim();
    const n=(k:string)=>val(k)?Number(val(k)):null;
    const payload={name:val('name'),slug:val('slug')||null,sku:val('sku')||null,
      productType:val('productType'),status:val('status'),description:val('description'),
      shortDescription:val('shortDescription')||null,currency:val('currency')||'INR',
      price:n('price'),compareAtPrice:n('compareAtPrice'),categoryId:n('categoryId'),
      featured:f.has('featured'),uniqueItem:f.has('uniqueItem'),stockQuantity:f.has('uniqueItem')&&n('stockQuantity')===0?1:(n('stockQuantity')??0),
      trackInventory:f.has('trackInventory'),lowStockThreshold:n('lowStockThreshold')??2,
      gemstoneSpecies:val('gemstoneSpecies')||null,variety:val('variety')||null,
      caratWeight:n('caratWeight'),shape:val('shape')||null,clarity:val('clarity')||null,
      cut:val('cut')||null,dimensions:val('dimensions')||null,color:val('color')||null,
      origin:val('origin')||null,treatment:val('treatment')||null,
      certificationLab:val('certificationLab')||null,certificateNumber:val('certificateNumber')||null,
      material:val('material')||null,jewelleryType:val('jewelleryType')||null};
    try{await adminApi.saveProduct(payload,id);router.push('/admin/products');router.refresh()}
    catch(err){setError(err instanceof Error?err.message:'Could not save product')}
    finally{setBusy(false)}
  }
  return <>
    <div className="admin-page-heading"><div><span className="eyebrow">CATALOG / PRODUCT</span><h1>{id?'Edit product':'Add product'}</h1><p>Fields marked with * are required.</p></div><Link className="secondary" href="/admin/products">Back to products</Link></div>
    {error&&<p className="admin-error">{error}</p>}
    {id&&!product&&!error?<p>Loading product…</p>:<form key={product?.id??(id?'loading':'new')} className="admin-form" onSubmit={submit}>
      <section className="admin-panel"><h2>Product details</h2><div className="form-grid">
        <label>Product name *<input name="name" required defaultValue={product?.name}/></label>
        <label>Slug<input name="slug" defaultValue={product?.slug}/></label>
        <label>SKU<input name="sku" defaultValue={product?.sku||''}/></label>
        <label>Product type *<select name="productType" defaultValue={product?.productType||'GEMSTONE'}><option value="GEMSTONE">Loose gemstone</option><option value="JEWELLERY">Gemstone jewellery</option></select></label>
        <label>Category<select name="categoryId" defaultValue={product?.category?categories.find(c=>c.slug===product.category?.slug)?.id||'':''}><option value="">No category</option>{categories.filter(c=>c.active).map(c=><option key={c.id} value={c.id}>{c.parentId?'— ':''}{c.name}</option>)}</select></label>
        <label>Status<select name="status" defaultValue={product?.status||'DRAFT'}><option value="DRAFT">Draft</option><option value="ACTIVE">Published</option></select></label>
        <label>Price *<input name="price" type="number" step="0.01" min="0" required defaultValue={product?.price}/></label>
        <label>Currency<select name="currency" defaultValue={product?.currency||'INR'}>{['INR','USD','EUR','GBP','AED'].map(c=><option key={c}>{c}</option>)}</select></label>
        <label>Compare-at price<input name="compareAtPrice" type="number" step="0.01" min="0" defaultValue={product?.compareAtPrice||''}/></label>
        <label>Short description<input name="shortDescription" maxLength={500} defaultValue={product?.shortDescription||''}/></label>
        <label className="form-span">Description<textarea name="description" rows={4} defaultValue={product?.description||''}/></label>
        <label className="check-label"><input name="featured" type="checkbox" defaultChecked={product?.featured}/> Featured product</label>
        <label className="check-label"><input name="uniqueItem" type="checkbox" defaultChecked={product?.uniqueItem}/> One-of-a-kind physical item</label>
      </div></section>
      <section className="admin-panel"><h2>Gemstone specifications</h2><div className="form-grid">
        {([['gemstoneSpecies','Species'],['variety','Variety'],['caratWeight','Weight (carats)'],['dimensions','Dimensions'],['shape','Shape'],['cut','Cut'],['color','Color'],['clarity','Clarity'],['origin','Origin'],['treatment','Treatment'],['certificationLab','Laboratory'],['certificateNumber','Certificate / report number']] as const).map(([name,label])=><label key={name}>{label}<input name={name} defaultValue={String(product?.[name]??'')}/></label>)}
      </div><p className="admin-help">Only enter origin, treatment or certification details when confirmed by reliable documentation.</p></section>
      <section className="admin-panel"><h2>Jewellery & inventory</h2><div className="form-grid">
        <label>Jewellery type<input name="jewelleryType" defaultValue={product?.jewelleryType||''}/></label>
        <label>Metal / material<input name="material" defaultValue={product?.material||''}/></label>
        <label>Stock quantity<input name="stockQuantity" type="number" min="0" defaultValue={product?.stockQuantity??(product?.uniqueItem?1:0)} readOnly={!!id}/></label>
        <label>Low stock threshold<input name="lowStockThreshold" type="number" min="0" defaultValue={product?.lowStockThreshold??2}/></label>
        <label className="check-label"><input name="trackInventory" type="checkbox" defaultChecked={product?.trackInventory??true}/> Track inventory</label>
      </div>{id&&<p className="admin-help">Use Inventory to adjust stock so each change is audited.</p>}</section>
      <div className="admin-form-actions"><button type="submit" className="primary" disabled={busy}>{busy?'Saving…':'Save product'}</button><button type="button" className="secondary" onClick={()=>router.push('/admin/products')}>Cancel</button></div>
    </form>}
    {product&&<ProductMediaManager product={product} onProductChange={setProduct}/>}
  </>;
}
