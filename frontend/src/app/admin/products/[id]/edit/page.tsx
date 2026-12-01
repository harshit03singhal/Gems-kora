import { AdminProductEditor } from '@/components/admin/admin-product-editor';
import {AdminVariants} from '@/components/admin/admin-variants';
export default async function Page({params}:{params:Promise<{id:string}>}){const {id}=await params;return <><AdminProductEditor id={id}/><AdminVariants id={id}/></>}
