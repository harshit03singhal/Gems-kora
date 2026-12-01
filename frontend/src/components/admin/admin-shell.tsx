'use client';
import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { useEffect, useState, type ReactNode } from 'react';
import { adminApi } from '@/lib/api/admin';

const links = [['/admin','Overview'],['/admin/products','Products'],['/admin/categories','Categories'],['/admin/inventory','Inventory'],['/admin/media','Media']];
export function AdminShell({ children }: { children: ReactNode }) {
 const router=useRouter(), pathname=usePathname(); const [user,setUser]=useState(''); const [error,setError]=useState('');
 useEffect(()=>{adminApi.me().then(x=>setUser(x.username)).catch(()=>router.replace('/admin/login'));},[router]);
 async function logout(){try{await adminApi.logout();router.replace('/admin/login');}catch(e){setError(e instanceof Error?e.message:'Could not sign out');}}
 if(pathname==='/admin/login')return <>{children}</>;
 if(!user)return <main className="admin-loading">Checking admin session…</main>;
 return <div className="admin-root"><aside className="admin-sidebar"><Link className="logo" href="/">Gemkora<small>ADMIN STUDIO</small></Link><div className="admin-nav-label">MANAGEMENT</div><nav>{links.map(([href,label])=><Link key={href} className={pathname===href?'active':''} href={href}>{label}</Link>)}</nav><div className="admin-side-note">A considered space for your catalog.</div></aside><div className="admin-main"><header className="admin-topbar"><div><span className="eyebrow">Gemkora / ADMIN</span><div className="admin-welcome">Welcome, {user}</div></div><button className="secondary" onClick={logout}>Sign out</button></header><div className="admin-content">{error&&<p className="admin-error">{error}</p>}{children}</div></div></div>;
}
