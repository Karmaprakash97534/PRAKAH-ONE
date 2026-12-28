import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Building2, Save, RefreshCw } from 'lucide-react';
const API_BASE = import.meta.env.VITE_API_BASE_URL || 'https://prakash-one-api.onrender.com';
type Profile = { businessName:string; ownerName:string; email:string; phone:string|null; address:string|null; gstin:string|null };
export default function BusinessSettingsPage() {
 const [profile,setProfile]=useState<Profile>({businessName:'',ownerName:'',email:'',phone:'',address:'',gstin:''});
 const [busy,setBusy]=useState(false); const [message,setMessage]=useState(''); const [error,setError]=useState('');
 const request=useCallback(async(path:string,options:RequestInit={})=>{
  const token=sessionStorage.getItem('prakash_one_token');
  const response=await fetch(API_BASE+path,{...options,headers:{'Content-Type':'application/json',Authorization:`Bearer ${token}`,...options.headers}});
  const data=await response.json().catch(()=>null); if(!response.ok)throw new Error(data?.message||data?.detail||'Request failed.'); return data;
 },[]);
 const load=useCallback(async()=>{setBusy(true);setError('');try{const data=await request('/api/settings/business') as Profile;setProfile({...data,phone:data.phone||'',address:data.address||'',gstin:data.gstin||''});}catch(e){setError(e instanceof Error?e.message:'Unable to load business settings.');}finally{setBusy(false);}},[request]);
 useEffect(()=>{void load();},[load]);
 function change(field:'businessName'|'ownerName'|'phone'|'address'|'gstin',value:string){setProfile(old=>({...old,[field]:value}));}
 async function save(event:FormEvent<HTMLFormElement>){event.preventDefault();setBusy(true);setError('');setMessage('');try{const data=await request('/api/settings/business',{method:'PUT',body:JSON.stringify({businessName:profile.businessName,ownerName:profile.ownerName,phone:profile.phone,address:profile.address,gstin:profile.gstin})}) as Profile;setProfile({...data,phone:data.phone||'',address:data.address||''});setMessage('Business profile saved successfully.');}catch(e){setError(e instanceof Error?e.message:'Unable to save business settings.');}finally{setBusy(false);}}
 return <section className="customer-page">
  <div className="panel settings-intro"><Building2 size={24}/><div><h2>Business profile</h2><p className="muted">These details will be available for your invoices and business workspace.</p></div></div>
  <form className="panel customer-form" onSubmit={save}><div className="form-grid">
   <label>Business name<input required maxLength={150} value={profile.businessName} onChange={e=>change('businessName',e.target.value)}/></label>
   <label>Owner name<input required maxLength={120} value={profile.ownerName} onChange={e=>change('ownerName',e.target.value)}/></label>
   <label>Email address<input type="email" value={profile.email} disabled/></label>
   <label>Business phone<input maxLength={20} value={profile.phone||''} placeholder="e.g. +91 98765 43210" onChange={e=>change('phone',e.target.value)}/></label>
   <label>GSTIN (optional)<input maxLength={15} minLength={15} pattern="[0-9]{2}[A-Za-z]{5}[0-9]{4}[A-Za-z][1-9A-Za-z]Z[0-9A-Za-z]" value={profile.gstin||''} placeholder="15-character GSTIN" onChange={e=>change('gstin',e.target.value.toUpperCase())}/></label>
   <label className="settings-address">Business address<textarea rows={3} maxLength={2000} value={profile.address||''} placeholder="Street, area, city, state, PIN code" onChange={e=>change('address',e.target.value)}/></label>
  </div>
  {error&&<p className="customer-error" role="alert">{error}</p>}{message&&<p className="settings-success" role="status">{message}</p>}
  <div className="form-actions"><button type="button" className="secondary" onClick={()=>void load()} disabled={busy}><RefreshCw size={15}/> Reload</button><button className="primary" disabled={busy}><Save size={15}/>{busy?'Saving…':'Save business profile'}</button></div>
  </form></section>;
}