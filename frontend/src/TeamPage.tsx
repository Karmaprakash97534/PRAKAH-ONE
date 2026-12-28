import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Copy, RefreshCw, UserPlus, X } from 'lucide-react';

const API_BASE=import.meta.env.VITE_API_BASE_URL||'https://prakash-one-api.onrender.com';
type Member={id:number;name:string;email:string;role:string;createdAt:string};
type Invite={id:number;email:string;role:string;createdAt:string;expiresAt:string};
type CreatedInvite={id:number;email:string;role:string;inviteToken:string;expiresAt:string;note:string};

export default function TeamPage(){
 const [members,setMembers]=useState<Member[]>([]);
 const [invites,setInvites]=useState<Invite[]>([]);
 const [email,setEmail]=useState('');
 const [role,setRole]=useState('EMPLOYEE');
 const [created,setCreated]=useState<CreatedInvite|null>(null);
 const [busy,setBusy]=useState(false);
 const [error,setError]=useState('');
 const [message,setMessage]=useState('');
 const request=useCallback(async(path:string,options:RequestInit={})=>{
  const token=sessionStorage.getItem('prakash_one_token');
  const response=await fetch(API_BASE+path,{...options,headers:{'Content-Type':'application/json',Authorization:'Bearer '+token,...options.headers}});
  if(response.status===204)return null;
  const data=await response.json().catch(()=>null);
  if(!response.ok)throw new Error(data?.message||data?.detail||'Team request failed.');
  return data;
 },[]);
 const load=useCallback(async()=>{
  setError('');
  try{const [m,i]=await Promise.all([request('/api/team'),request('/api/team/invitations')]);setMembers(m as Member[]);setInvites(i as Invite[]);}
  catch(e){setError(e instanceof Error?e.message:'Unable to load team.');}
 },[request]);
 useEffect(()=>{void load();},[load]);
 async function createInvite(e:FormEvent<HTMLFormElement>){
  e.preventDefault();setBusy(true);setError('');setMessage('');setCreated(null);
  try{const data=await request('/api/team/invitations',{method:'POST',body:JSON.stringify({email,role})}) as CreatedInvite;setCreated(data);setEmail('');await load();}
  catch(e){setError(e instanceof Error?e.message:'Unable to create invitation.');}
  finally{setBusy(false);}
 }
 async function revoke(id:number){
  setBusy(true);setError('');setMessage('');
  try{await request('/api/team/invitations/'+id,{method:'DELETE'});setMessage('Invitation revoked.');await load();}
  catch(e){setError(e instanceof Error?e.message:'Unable to revoke invitation.');}
  finally{setBusy(false);}
 }
 const inviteLink=created?window.location.origin+'/?invite='+encodeURIComponent(created.inviteToken):'';
 async function copy(text:string,label:string){
  try{await navigator.clipboard.writeText(text);setMessage(label+' copied to clipboard.');}
  catch{setError('Clipboard access was blocked. Select and copy the invitation link manually.');}
 }
 return <section className="team-page">
  <div className="panel team-intro"><div><h2>Team access</h2><p className="muted">Invite trusted staff to work inside this business workspace.</p></div><button className="secondary" onClick={()=>void load()}><RefreshCw size={15}/> Refresh</button></div>
  {error&&<p className="customer-error" role="alert">{error}</p>}{message&&<p className="team-message" role="status">{message}</p>}
  <form className="panel team-invite-form" onSubmit={createInvite}>
   <div><h2>Invite a team member</h2><p className="muted">The invitation token expires after 48 hours and can be used once.</p></div>
   <label>Email address<input type="email" required maxLength={255} value={email} onChange={e=>setEmail(e.target.value)} placeholder="employee@business.com"/></label>
   <label>Access role<select value={role} onChange={e=>setRole(e.target.value)}><option value="EMPLOYEE">Employee</option><option value="ADMIN">Admin</option></select></label>
   <button className="primary" disabled={busy}><UserPlus size={16}/>{busy?'Working…':'Create invitation'}</button>
  </form>
  {created&&<article className="panel created-invite"><h3>Invitation created</h3><p className="muted">Share this link with {created.email}. The API does not send email automatically.</p><div className="invite-link"><code>{inviteLink}</code><button className="secondary" onClick={()=>void copy(inviteLink,'Invitation link')}><Copy size={15}/> Copy link</button></div><p className="muted">Expires: {new Date(created.expiresAt).toLocaleString('en-IN')}</p></article>}
  <div className="panel"><div className="team-section-title"><div><h2>Team members</h2><p className="muted">Accounts connected to this business.</p></div><b>{members.length}</b></div>
   {members.length===0?<p className="muted">No team members found.</p>:<div className="table-scroll"><table className="customer-table"><thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Joined</th></tr></thead><tbody>{members.map(m=><tr key={m.id}><td><b>{m.name}</b></td><td>{m.email}</td><td><span className="stock-badge">{m.role}</span></td><td>{new Date(m.createdAt).toLocaleDateString('en-IN')}</td></tr>)}</tbody></table></div>}
  </div>
  <div className="panel"><div className="team-section-title"><div><h2>Pending invitations</h2><p className="muted">Unaccepted invitations that have not expired.</p></div><b>{invites.length}</b></div>
   {invites.length===0?<p className="muted">No pending invitations.</p>:<div className="table-scroll"><table className="customer-table"><thead><tr><th>Email</th><th>Role</th><th>Expires</th><th>Action</th></tr></thead><tbody>{invites.map(i=><tr key={i.id}><td>{i.email}</td><td>{i.role}</td><td>{new Date(i.expiresAt).toLocaleString('en-IN')}</td><td><button className="icon-button danger" disabled={busy} onClick={()=>void revoke(i.id)} aria-label={'Revoke invitation for '+i.email}><X size={16}/></button></td></tr>)}</tbody></table></div>}
  </div>
 </section>;
}
