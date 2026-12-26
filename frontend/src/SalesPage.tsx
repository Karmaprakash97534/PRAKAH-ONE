import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Plus, X, Receipt, RefreshCw, Trash2 } from 'lucide-react';

const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';
type Customer = { id:number; customerName:string };
type Product = { id:number; sku:string; productName:string; sellingPrice:number; stockQuantity:number; unit:string|null };
type SaleItem = { productId:number; sku:string; productName:string; quantity:number; unitPrice:number; lineTotal:number };
type Sale = { id:number; invoiceNumber:string; customerId:number|null; customerName:string; subtotal:number; total:number; status:string; createdAt:string; items:SaleItem[] };
type BusinessProfile = { businessName:string; ownerName:string; email:string; phone:string|null; address:string|null; gstin:string|null };
type DraftLine = { productId:string; quantity:string };

export default function SalesPage() {
  const [sales,setSales]=useState<Sale[]>([]);
  const [customers,setCustomers]=useState<Customer[]>([]);
  const [products,setProducts]=useState<Product[]>([]);
  const [customerId,setCustomerId]=useState('');
  const [lines,setLines]=useState<DraftLine[]>([{productId:'',quantity:'1'}]);
  const [showForm,setShowForm]=useState(false);
  const [busy,setBusy]=useState(false);
  const [error,setError]=useState('');
  const [selectedSale,setSelectedSale]=useState<Sale|null>(null);
  const [businessProfile,setBusinessProfile]=useState<BusinessProfile|null>(null);
  const [invoiceBusy,setInvoiceBusy]=useState(false);

  const request=useCallback(async(path:string,options:RequestInit={})=>{
    const token=sessionStorage.getItem('prakash_one_token');
    const response=await fetch(`${API_BASE}${path}`,{...options,headers:{'Content-Type':'application/json',Authorization:`Bearer ${token}`,...options.headers}});
    const data=await response.json().catch(()=>null);
    if(!response.ok)throw new Error(data?.message||data?.detail||'Request failed. Please try again.');
    return data;
  },[]);

  const load=useCallback(async()=>{
    setBusy(true);setError('');
    try{
      const [saleRows,customerRows,productRows]=await Promise.all([
        request('/api/sales'),request('/api/customers'),request('/api/products')
      ]);
      setSales(saleRows as Sale[]);setCustomers(customerRows as Customer[]);setProducts(productRows as Product[]);
    }catch(e){setError(e instanceof Error?e.message:'Unable to load sales.');}
    finally{setBusy(false);}
  },[request]);
  useEffect(()=>{void load();},[load]);

  function close(){setShowForm(false);setCustomerId('');setLines([{productId:'',quantity:'1'}]);}
  async function openInvoice(id:number){
    setInvoiceBusy(true);setError('');
    try{
      const [sale,profile]=await Promise.all([request(`/api/sales/${id}`),request('/api/settings/business').catch(()=>null)]);
      setSelectedSale(sale as Sale);setBusinessProfile(profile as BusinessProfile|null);
    }
    catch(e){setError(e instanceof Error?e.message:'Unable to load invoice details.');}
    finally{setInvoiceBusy(false);}
  }
  function updateLine(index:number,patch:Partial<DraftLine>){
    setLines(old=>old.map((line,i)=>i===index?{...line,...patch}:line));
  }
  const money=(value:number)=>new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR',maximumFractionDigits:2}).format(value);
  const estimated=lines.reduce((sum,line)=>{
    const p=products.find(item=>item.id===Number(line.productId));
    return sum+(p? p.sellingPrice*Math.max(0,Number(line.quantity)||0):0);
  },0);

  async function createSale(event:FormEvent<HTMLFormElement>){
    event.preventDefault();setError('');
    const items=lines.filter(line=>line.productId).map(line=>({productId:Number(line.productId),quantity:Number(line.quantity)}));
    if(!items.length){setError('Add at least one product to the invoice.');return;}
    if(items.some(item=>!Number.isInteger(item.quantity)||item.quantity<1)){setError('Each quantity must be a whole number greater than zero.');return;}
    if(new Set(items.map(item=>item.productId)).size!==items.length){setError('A product can appear only once. Please combine its quantity.');return;}
    setBusy(true);
    try{
      await request('/api/sales',{method:'POST',body:JSON.stringify({customerId:customerId?Number(customerId):null,items})});
      close();await load();
    }catch(e){setError(e instanceof Error?e.message:'Unable to create invoice.');}
    finally{setBusy(false);}
  }

  if(selectedSale){
    return <section className="customer-page">
      <div className="customer-toolbar invoice-toolbar"><button className="secondary" onClick={()=>setSelectedSale(null)}>← Back to invoices</button><button className="primary" onClick={()=>window.print()}>Print / Save as PDF</button></div>
      <article className="panel invoice-print-view">
        <div className="invoice-heading"><div><div className="logo">P<span>1</span></div><h1>{businessProfile?.businessName||'Prakash One'}</h1><p className="muted">{businessProfile?.ownerName||'Business management'}</p>{businessProfile?.phone&&<p className="muted">Phone: {businessProfile.phone}</p>}{businessProfile?.email&&<p className="muted">{businessProfile.email}</p>}{businessProfile?.gstin&&<p className="muted">GSTIN: {businessProfile.gstin}</p>}{businessProfile?.address&&<p className="muted">{businessProfile.address}</p>}</div><div className="invoice-title"><span>SALES INVOICE</span><h2>{selectedSale.invoiceNumber}</h2><small>{new Date(selectedSale.createdAt).toLocaleString('en-IN')}</small></div></div>
        <div className="invoice-parties"><div><small>BILL TO</small><b>{selectedSale.customerName}</b></div><div><small>INVOICE STATUS</small><b>{selectedSale.status}</b></div></div>
        <div className="table-scroll"><table className="customer-table invoice-items"><thead><tr><th>#</th><th>Product</th><th>SKU</th><th>Qty</th><th>Unit price</th><th>Amount</th></tr></thead><tbody>{selectedSale.items.map((item,index)=><tr key={`${item.productId}-${index}`}><td>{index+1}</td><td><b>{item.productName}</b></td><td>{item.sku}</td><td>{item.quantity}</td><td>{money(item.unitPrice)}</td><td><b>{money(item.lineTotal)}</b></td></tr>)}</tbody></table></div>
        <div className="invoice-total"><span>Subtotal</span><b>{money(selectedSale.subtotal)}</b><span>Total due</span><strong>{money(selectedSale.total)}</strong></div>
        <p className="invoice-thanks">Thank you for your business.</p>
      </article>
    </section>;
  }

  return <section className="customer-page">
    <div className="customer-toolbar">
      <div className="muted">Create invoices and automatically deduct sold quantities from stock.</div>
      <button className="primary" onClick={()=>setShowForm(true)}><Plus size={17}/> New sale</button>
    </div>
    {error&&<p className="customer-error" role="alert">{error}</p>}
    {invoiceBusy&&<p className="muted">Loading invoice details…</p>}
    {showForm&&<form className="customer-form panel" onSubmit={createSale}>
      <div className="form-title"><div><h2>Create sales invoice</h2><p className="muted">Prices are taken from your product catalogue.</p></div><button type="button" className="icon-button" onClick={close} aria-label="Close form"><X size={18}/></button></div>
      <label className="sale-customer-label">Customer (optional)
        <select value={customerId} onChange={e=>setCustomerId(e.target.value)}><option value="">Walk-in customer</option>{customers.map(c=><option key={c.id} value={c.id}>{c.customerName}</option>)}</select>
      </label>
      <div className="sale-lines">
        {lines.map((line,index)=>{
          const selected=products.find(p=>p.id===Number(line.productId));
          return <div className="sale-line" key={index}>
            <label>Product
              <select required value={line.productId} onChange={e=>updateLine(index,{productId:e.target.value})}>
                <option value="">Select product</option>{products.map(p=><option key={p.id} value={p.id}>{p.productName} · {p.sku} · Stock {p.stockQuantity}</option>)}
              </select>
            </label>
            <label>Quantity
              <input required type="number" min="1" max={selected?.stockQuantity||1000000} step="1" value={line.quantity} onChange={e=>updateLine(index,{quantity:e.target.value})}/>
            </label>
            <div className="sale-line-price"><span>Unit price</span><b>{selected?money(selected.sellingPrice):'—'}</b></div>
            <button type="button" className="icon-button danger" aria-label="Remove item" disabled={lines.length===1} onClick={()=>setLines(old=>old.filter((_,i)=>i!==index))}><Trash2 size={16}/></button>
          </div>;
        })}
      </div>
      <button type="button" className="secondary add-line" onClick={()=>setLines(old=>[...old,{productId:'',quantity:'1'}])}><Plus size={15}/> Add another product</button>
      <div className="sale-total"><span>Estimated invoice total</span><b>{money(estimated)}</b></div>
      <p className="muted">The server checks stock and calculates the final amount. An unsuccessful sale will not change inventory.</p>
      <div className="form-actions"><button type="button" className="secondary" onClick={close}>Cancel</button><button className="primary" disabled={busy}>{busy?'Creating…':'Create invoice'}</button></div>
    </form>}
    <div className="customer-summary"><div><b>{sales.length}</b><span> invoices</span></div><button className="icon-button" onClick={()=>void load()} aria-label="Refresh sales"><RefreshCw size={16}/></button></div>
    <div className="panel customer-table-wrap">
      {busy&&sales.length===0?<div className="customer-empty">Loading invoices…</div>:sales.length===0?<div className="customer-empty"><Receipt size={32}/><b>No sales recorded yet</b><span>Create your first invoice to track revenue and update inventory.</span><button className="primary" onClick={()=>setShowForm(true)}><Plus size={16}/> Create first sale</button></div>:
      <div className="table-scroll"><table className="customer-table sales-table"><thead><tr><th>Invoice</th><th>Customer</th><th>Items</th><th>Date</th><th>Total</th><th>Status</th></tr></thead><tbody>
        {sales.map(s=><tr key={s.id}><td><button className="invoice-link" onClick={()=>void openInvoice(s.id)} disabled={invoiceBusy}><b>{s.invoiceNumber}</b></button><small>#{s.id}</small></td><td>{s.customerName}</td><td>{s.items.reduce((n,i)=>n+i.quantity,0)} units<small>{s.items.map(i=>i.productName).join(', ')}</small></td><td>{new Date(s.createdAt).toLocaleDateString('en-IN')}</td><td><b>{money(s.total)}</b></td><td><span className="stock-badge">{s.status}</span></td></tr>)}
      </tbody></table></div>}
    </div>
  </section>;
}
