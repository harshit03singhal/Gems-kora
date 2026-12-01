'use client';
import {useEffect,useState,type FormEvent} from 'react';
import {adminApi} from '@/lib/api/admin';
import type {MediaRole,MediaType,Product,ProductMedia} from '@/types/catalog';

const MAX_FILE_SIZE=20*1024*1024;
const roleOptions:Record<MediaType,Array<[MediaRole,string]>>={
 IMAGE:[['PRIMARY_IMAGE','Primary image'],['GALLERY','Gallery image'],['FRONT_VIEW','Front view'],['SIDE_VIEW','Side view'],['MACRO','Macro photography']],
 VIDEO:[['PRODUCT_DEMO','Product demonstration'],['GEMSTONE_ROTATION','Gemstone rotation'],['JEWELLERY_DEMO','Jewellery demonstration']],
 CERTIFICATE:[['CERTIFICATE','Certificate / report']],
};
const accept:Record<MediaType,string>={IMAGE:'image/jpeg,image/png,image/webp,image/gif',VIDEO:'video/mp4,video/webm,video/quicktime',CERTIFICATE:'application/pdf,.pdf'};

export function ProductMediaManager({product,onProductChange}:{product:Product;onProductChange:(product:Product)=>void}){
 const [mediaType,setMediaType]=useState<MediaType>('IMAGE'),[role,setRole]=useState<MediaRole>('PRIMARY_IMAGE'),[files,setFiles]=useState<File[]>([]);
 const [altText,setAltText]=useState(''),[lab,setLab]=useState(''),[report,setReport]=useState(''),[reference,setReference]=useState(''),[verification,setVerification]=useState(''),[publicCertificate,setPublicCertificate]=useState(false),[primary,setPrimary]=useState(true);
 const [cloudinary,setCloudinary]=useState<boolean|null>(null),[progress,setProgress]=useState(0),[busy,setBusy]=useState(false),[error,setError]=useState(''),[message,setMessage]=useState('');
 useEffect(()=>{adminApi.mediaConfig().then(c=>setCloudinary(c.cloudinaryConfigured)).catch(e=>setError(e instanceof Error?e.message:'Could not load media configuration'))},[]);
 function changeType(value:MediaType){setMediaType(value);setRole(roleOptions[value][0][0]);setFiles([]);setPrimary(value==='IMAGE')}
 function validMime(file:File){return mediaType==='IMAGE'?['image/jpeg','image/png','image/webp','image/gif'].includes(file.type):mediaType==='VIDEO'?['video/mp4','video/webm','video/quicktime'].includes(file.type):file.type==='application/pdf'}
 async function upload(event:FormEvent){event.preventDefault();if(!files.length)return;setBusy(true);setError('');setMessage('');setProgress(0);
  try{
   for(let i=0;i<files.length;i++){
    const file=files[i];if(!validMime(file))throw new Error(`${file.name}: file contents must match the selected media type.`);if(file.size<1||file.size>MAX_FILE_SIZE)throw new Error(`${file.name}: files must be between 1 byte and 20 MB.`);
    const filePrimary=mediaType==='IMAGE'&&primary&&i===0;
    const itemRole=mediaType==='IMAGE'&&i>0&&role==='PRIMARY_IMAGE'?'GALLERY':role;
    const metadata={type:mediaType,role:itemRole,mimeType:file.type,fileSize:file.size,originalFilename:file.name,altText:altText||file.name,certificateLab:mediaType==='CERTIFICATE'?lab:null,certificateNumber:mediaType==='CERTIFICATE'?report:null,documentReference:mediaType==='CERTIFICATE'?reference:null,verificationUrl:mediaType==='CERTIFICATE'?verification||null:null,certificatePublic:mediaType==='CERTIFICATE'&&publicCertificate,primary:filePrimary};
    let saved:Product;
    if(cloudinary){
     const signed=await adminApi.mediaSignature(product.id,metadata);
     await adminApi.uploadMediaToCloudinary(signed,file,p=>setProgress(Math.round((i*100+p)/files.length)));
     saved=await adminApi.registerMedia(product.id,{publicId:signed.publicId,displayOrder:product.media.length+i,metadata});
    }else{
     const form=new FormData();form.set('file',file);form.set('type',mediaType);form.set('role',itemRole);form.set('altText',altText||file.name);form.set('displayOrder',String(product.media.length+i));form.set('primary',String(filePrimary));form.set('certificateLab',lab);form.set('certificateNumber',report);form.set('documentReference',reference);form.set('verificationUrl',verification);form.set('certificatePublic',String(publicCertificate));
     saved=await adminApi.uploadMedia(product.id,form,p=>setProgress(Math.round((i*100+p)/files.length)));
    }
    onProductChange(saved);
   }
   setFiles([]);setAltText('');setMessage(`${files.length} ${files.length===1?'file':'files'} uploaded and attached.`);setProgress(100);
  }catch(e){setError(e instanceof Error?e.message:'Media upload failed.');}
  finally{setBusy(false)}
 }
 async function updateMedia(action:()=>Promise<Product>,success:string){setError('');setMessage('');try{onProductChange(await action());setMessage(success)}catch(e){setError(e instanceof Error?e.message:'Media update failed.')}}
 async function remove(media:ProductMedia){if(!confirm(`Delete “${media.altText||media.type}” from this product?`))return;await updateMedia(()=>adminApi.removeMedia(product.id,media.id),'Media deleted.')}
 async function reorder(index:number,delta:-1|1){const sorted=[...product.media].sort((a,b)=>a.displayOrder-b.displayOrder);const target=index+delta;if(target<0||target>=sorted.length)return;[sorted[index],sorted[target]]=[sorted[target],sorted[index]];await updateMedia(()=>adminApi.reorderMedia(product.id,sorted.map(m=>m.id)),'Media order saved.')}
 async function openCertificate(media:ProductMedia){try{const result=await adminApi.mediaAccess(product.id,media.id);window.open(result.url,'_blank','noopener,noreferrer')}catch(e){setError(e instanceof Error?e.message:'Could not open certificate.')}}
 return <section className="admin-panel product-media-manager"><div className="admin-panel-head"><div><h2>Product media</h2><p>Manage product photographs, videos and restricted certificate documents.</p></div></div>
  {error&&<p className="admin-error" role="alert">{error}</p>}{message&&<p className="admin-success" role="status">{message}</p>}
  <form className="admin-form media-upload-form" onSubmit={upload}>
   <div className="form-grid"><label>Media type<select value={mediaType} onChange={e=>changeType(e.target.value as MediaType)}><option value="IMAGE">Product image</option><option value="VIDEO">Product video</option><option value="CERTIFICATE">Certificate / report</option></select></label>
    <label>Media role<select value={role} onChange={e=>setRole(e.target.value as MediaRole)}>{roleOptions[mediaType].map(([value,label])=><option key={value} value={value}>{label}</option>)}</select></label>
    <label className="form-span">Choose file{mediaType==='IMAGE'?'s':''}<input key={mediaType} type="file" accept={accept[mediaType]} multiple={mediaType==='IMAGE'} onChange={e=>setFiles(Array.from(e.target.files||[]))} required/></label>
    <label className="form-span">Alt text / label<input maxLength={255} value={altText} onChange={e=>setAltText(e.target.value)} placeholder="Describe what the product image shows"/></label>
    {mediaType==='IMAGE'&&<label className="check-label"><input type="checkbox" checked={primary} onChange={e=>setPrimary(e.target.checked)}/> Set as primary image</label>}
    {mediaType==='CERTIFICATE'&&<><label>Laboratory<input maxLength={120} value={lab} onChange={e=>setLab(e.target.value)} placeholder="e.g. GIA"/></label><label>Report number<input maxLength={120} value={report} onChange={e=>setReport(e.target.value)}/></label><label>Document reference<input maxLength={255} value={reference} onChange={e=>setReference(e.target.value)} placeholder="Certificate document name"/></label><label>Verification URL<input type="url" pattern="https://.*" value={verification} onChange={e=>setVerification(e.target.value)} placeholder="https://"/></label><label className="check-label"><input type="checkbox" checked={publicCertificate} onChange={e=>setPublicCertificate(e.target.checked)}/> Show certificate details publicly</label><p className="admin-help form-span">The PDF remains private and is only accessible to admins. This option publishes its lab, report number, reference and verification link.</p></>}
   </div>
   {busy&&<div className="media-progress"><progress max="100" value={progress}/><span>{progress}%</span></div>}
   {files.length>0&&<p className="admin-help">{files.length} selected · each file must be 20 MB or smaller · {cloudinary===null?'Checking storage…':cloudinary?'Signed Cloudinary upload':'Local development storage (Cloudinary is not configured)'}</p>}
   <button className="primary" disabled={busy||!files.length||cloudinary===null}>{busy?'Uploading…':'Upload and attach'}</button>
  </form>
  <div className="media-attached-list">{product.media.length? [...product.media].sort((a,b)=>a.displayOrder-b.displayOrder).map((media,index)=><article className="media-admin-row" key={media.id}>
   {media.type==='IMAGE'&&media.url?<img src={media.thumbnailUrl||media.url} alt={media.altText||''}/>:media.type==='VIDEO'&&media.url?<video src={media.url} controls preload="metadata"/>:<span className="media-file">PDF</span>}
   <div><strong>{media.altText||media.type}{media.primary?' · Primary':''}</strong><small>{media.type} · {media.role.replaceAll('_',' ')}{media.fileSize?` · ${(media.fileSize/1024/1024).toFixed(1)} MB`:''}{media.certificateNumber?` · ${media.certificateNumber}`:''}</small></div>
   <div className="media-row-actions"><button className="table-action" disabled={index===0} onClick={()=>void reorder(index,-1)} aria-label="Move media up">↑</button><button className="table-action" disabled={index===product.media.length-1} onClick={()=>void reorder(index,1)} aria-label="Move media down">↓</button>{media.type==='IMAGE'&&!media.primary&&<button className="table-action" onClick={()=>void updateMedia(()=>adminApi.setPrimaryMedia(product.id,media.id),'Primary image updated.')}>Make primary</button>}{media.type==='CERTIFICATE'&&<button className="table-action" onClick={()=>void openCertificate(media)}>Open privately</button>}<button className="table-action" onClick={()=>void remove(media)}>Delete</button></div>
  </article>):<p className="admin-help">No media has been attached to this product.</p>}</div>
 </section>;
}
