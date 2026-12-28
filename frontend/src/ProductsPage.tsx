import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Plus, Search, Pencil, Trash2, X, Package, RefreshCw, AlertTriangle, ArrowDownUp } from 'lucide-react';

const API_BASE = import.meta.env.VITE_API_BASE_URL || 'https://prakash-one-api.onrender.com';
type Product = { id:number; sku:string; productName:string; category:string|null; unit:string|null; purchasePrice:number; sellingPrice:number; stockQuantity:number; lowStockThreshold:number; lowStock:boolean; createdAt:string };
type Draft = { sku:string; productName:string; category:string; unit:string; purchasePrice:string; sellingPrice:string; stockQuantity:string; lowStockThreshold:string };
type StockMovement = { id:number; productId:number; quantityChange:number; quantityBefore:number; quantityAfter:number; note:string|null; createdAt:string };
const blank:Draft = {sku:'',productName:'',category:'',unit:'pcs',purchasePrice:'0',sellingPrice:'0',stockQuantity:'0',lowStockThreshold:'5'};

export default function ProductsPage() {
  const [products,setProducts] = useState<Product[]>([]);
  const [search,setSearch] = useState('');
  const [draft,setDraft] = useState<Draft>(blank);
  const [editing,setEditing] = useState<number|null>(null);
  const [showForm,setShowForm] = useState(false);
  const [busy,setBusy] = useState(false);
  const [error,setError] = useState('');
  const [stockProduct,setStockProduct] = useState<Product|null>(null);
  const [stockChange,setStockChange] = useState('');
  const [stockNote,setStockNote] = useState('');
  const [historyProduct,setHistoryProduct] = useState<Product|null>(null);
  const [movements,setMovements] = useState<StockMovement[]>([]);
  const [historyBusy,setHistoryBusy] = useState(false);

  const request = useCallback(async (path:string, options:RequestInit={}) => {
    const token=sessionStorage.getItem('prakash_one_token');
    const response=await fetch(`${API_BASE}${path}`,{...options,headers:{'Content-Type':'application/json',Authorization:`Bearer ${token}`,...options.headers}});
    if(response.status===204) return null;
    const data=await response.json().catch(()=>({}));
    if(!response.ok) throw new Error(data.message||data.detail||'Request failed. Please try again.');
    return data;
  },[]);

  const load = useCallback(async () => {
    setBusy(true);setError('');
    try { const q=search.trim()? `?search=${encodeURIComponent(search.trim())}`:''; setProducts(await request(`/api/products${q}`) as Product[]); }
    catch(e){setError(e instanceof Error?e.message:'Unable to load products.');}
    finally{setBusy(false);}
  },[request,search]);

  useEffect(()=>{const timer=window.setTimeout(()=>{void load();},250);return()=>window.clearTimeout(timer);},[load]);

  function edit(product:Product){
    setEditing(product.id);
    setDraft({sku:product.sku,productName:product.productName,category:product.category||'',unit:product.unit||'',purchasePrice:String(product.purchasePrice),sellingPrice:String(product.sellingPrice),stockQuantity:String(product.stockQuantity),lowStockThreshold:String(product.lowStockThreshold)});
    setShowForm(true);
  }
  function close(){setShowForm(false);setEditing(null);setDraft(blank);}

  async function save(event:FormEvent<HTMLFormElement>){
    event.preventDefault();setBusy(true);setError('');
    const payload={...draft,purchasePrice:Number(draft.purchasePrice),sellingPrice:Number(draft.sellingPrice),stockQuantity:Number(draft.stockQuantity),lowStockThreshold:Number(draft.lowStockThreshold)};
    try{await request(editing?`/api/products/${editing}`:'/api/products',{method:editing?'PUT':'POST',body:JSON.stringify(payload)});close();await load();}
    catch(e){setError(e instanceof Error?e.message:'Unable to save product.');}
    finally{setBusy(false);}
  }
  async function adjustStock(event:FormEvent<HTMLFormElement>){
    event.preventDefault(); if(!stockProduct)return;
    const quantityChange=Number(stockChange);
    if(!Number.isInteger(quantityChange)||quantityChange===0){setError('Enter a non-zero whole number. Use a negative number for stock out.');return;}
    setBusy(true);setError('');
    try{await request(`/api/products/${stockProduct.id}/stock-adjustments`,{method:'POST',body:JSON.stringify({quantityChange,note:stockNote})});setStockProduct(null);setStockChange('');setStockNote('');await load();}
    catch(e){setError(e instanceof Error?e.message:'Unable to adjust stock.');}
    finally{setBusy(false);}
  }
  async function showHistory(product:Product){
    setHistoryProduct(product);setMovements([]);setHistoryBusy(true);setError('');
    try{const data=await request(`/api/products/${product.id}/stock-movements`) as StockMovement[];setMovements(data);}
    catch(e){setError(e instanceof Error?e.message:'Unable to load stock history.');}
    finally{setHistoryBusy(false);}
  }
  async function remove(product:Product){
    if(!window.confirm(`Delete ${product.productName}?`))return;
    setBusy(true);setError('');
    try{await request(`/api/products/${product.id}`,{method:'DELETE'});await load();}
    catch(e){setError(e instanceof Error?e.message:'Unable to delete product.');}
    finally{setBusy(false);}
  }

  const lowCount=products.filter(p=>p.lowStock).length;
  const money=(value:number)=>new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR',maximumFractionDigits:2}).format(value);

  return <section className="customer-page">
    <div className="customer-toolbar">
      <div className="customer-search"><Search size={17}/><input aria-label="Search products" placeholder="Search by product name..." value={search} onChange={e=>setSearch(e.target.value)}/></div>
      <button className="primary" onClick={()=>{setEditing(null);setDraft(blank);setShowForm(true);}}><Plus size={17}/> Add product</button>
    </div>
    {error&&<p className="customer-error" role="alert">{error}</p>}
    <div className="inventory-metrics">
      <div className="panel"><span>Total products</span><b>{products.length}</b></div>
      <div className="panel"><span>Low stock items</span><b className={lowCount?'low-number':''}>{lowCount}</b></div>
      <div className="panel"><span>Units in stock</span><b>{products.reduce((sum,p)=>sum+p.stockQuantity,0)}</b></div>
    </div>
    {historyProduct&&<div className="customer-form panel">
      <div className="form-title"><div><h2>Stock movement history: {historyProduct.productName}</h2><p className="muted">Latest stock changes, including quantity before and after each adjustment.</p></div><button type="button" className="icon-button" onClick={()=>setHistoryProduct(null)} aria-label="Close stock history"><X size={18}/></button></div>
      {historyBusy?<div className="customer-empty">Loading stock history...</div>:movements.length===0?<div className="customer-empty">No stock movements recorded yet.</div>:<div className="table-scroll"><table className="customer-table"><thead><tr><th>Date</th><th>Change</th><th>Before</th><th>After</th><th>Note</th></tr></thead><tbody>{movements.map(m=><tr key={m.id}><td>{new Date(m.createdAt).toLocaleString('en-IN')}</td><td><b className={m.quantityChange<0?'low-number':''}>{m.quantityChange>0?'+':''}{m.quantityChange}</b></td><td>{m.quantityBefore}</td><td>{m.quantityAfter}</td><td>{m.note||'—'}</td></tr>)}</tbody></table></div>}
    </div>}
    {stockProduct&&<form className="customer-form panel" onSubmit={adjustStock}>
      <div className="form-title"><div><h2>Adjust stock: {stockProduct.productName}</h2><p className="muted">Current stock: {stockProduct.stockQuantity} {stockProduct.unit||'units'}. Add stock with a positive number or remove stock with a negative number.</p></div><button type="button" className="icon-button" onClick={()=>setStockProduct(null)} aria-label="Close stock adjustment"><X size={18}/></button></div>
      <div className="form-grid"><label>Quantity change *<input required type="number" step="1" value={stockChange} onChange={e=>setStockChange(e.target.value)} placeholder="e.g. 10 or -2"/></label><label>Reason / note<input maxLength={240} value={stockNote} onChange={e=>setStockNote(e.target.value)} placeholder="Purchase, damaged, correction..."/></label></div>
      <div className="form-actions"><button type="button" className="secondary" onClick={()=>setStockProduct(null)}>Cancel</button><button className="primary" disabled={busy}>{busy?'Updating...':'Update stock'}</button></div>
    </form>}
    {showForm&&<form className="customer-form panel" onSubmit={save}>
      <div className="form-title"><div><h2>{editing?'Edit product':'Add product to inventory'}</h2><p className="muted">Add prices and current stock quantity.</p></div><button type="button" className="icon-button" onClick={close} aria-label="Close form"><X size={18}/></button></div>
      <div className="form-grid">
        <label>Product name *<input required maxLength={180} value={draft.productName} onChange={e=>setDraft({...draft,productName:e.target.value})} placeholder="e.g. Copper Wire 1.5mm"/></label>
        <label>SKU / Product code *<input required maxLength={80} value={draft.sku} onChange={e=>setDraft({...draft,sku:e.target.value})} placeholder="e.g. WIRE-001"/></label>
        <label>Category<input maxLength={100} value={draft.category} onChange={e=>setDraft({...draft,category:e.target.value})} placeholder="Electrical"/></label>
        <label>Unit<input maxLength={20} value={draft.unit} onChange={e=>setDraft({...draft,unit:e.target.value})} placeholder="pcs, box, kg, roll"/></label>
        <label>Purchase price (₹) *<input required type="number" min="0" step="0.01" value={draft.purchasePrice} onChange={e=>setDraft({...draft,purchasePrice:e.target.value})}/></label>
        <label>Selling price (₹) *<input required type="number" min="0" step="0.01" value={draft.sellingPrice} onChange={e=>setDraft({...draft,sellingPrice:e.target.value})}/></label>
        {editing===null ? <label>Opening stock *<input required type="number" min="0" step="1" value={draft.stockQuantity} onChange={e=>setDraft({...draft,stockQuantity:e.target.value})}/></label> : <div className="form-note" role="note"><b>Current stock: {draft.stockQuantity}</b><span>Stock is changed only through Adjust stock, so every increase or decrease is recorded in stock history.</span></div>}
        <label>Low stock alert at *<input required type="number" min="0" step="1" value={draft.lowStockThreshold} onChange={e=>setDraft({...draft,lowStockThreshold:e.target.value})}/></label>
      </div>
      <div className="form-actions"><button type="button" className="secondary" onClick={close}>Cancel</button><button className="primary" disabled={busy}>{busy?'Saving...':editing?'Update product':'Save product'}</button></div>
    </form>}
    <div className="customer-summary"><div><b>{products.length}</b><span> {products.length===1?'product':'products'}{lowCount>0&&<em className="low-stock-note"> · {lowCount} need restocking</em>}</span></div><button className="icon-button" onClick={()=>void load()} aria-label="Refresh products"><RefreshCw size={16}/></button></div>
    <div className="panel customer-table-wrap">
      {busy&&products.length===0?<div className="customer-empty">Loading inventory...</div>:products.length===0?<div className="customer-empty"><Package size={32}/><b>{search?'No matching products':'Your inventory is empty'}</b><span>{search?'Try another product name.':'Add your first product to start tracking stock and prices.'}</span>{!search&&<button className="primary" onClick={()=>setShowForm(true)}><Plus size={16}/> Add first product</button>}</div>:
      <div className="table-scroll"><table className="customer-table product-table"><thead><tr><th>Product</th><th>SKU</th><th>Purchase</th><th>Selling</th><th>Stock</th><th>Status</th><th>Actions</th></tr></thead><tbody>
        {products.map(p=><tr key={p.id}><td><b>{p.productName}</b><small>{p.category||'Uncategorised'}</small></td><td>{p.sku}</td><td>{money(p.purchasePrice)}</td><td>{money(p.sellingPrice)}</td><td><b>{p.stockQuantity} {p.unit||'units'}</b><small>Alert at {p.lowStockThreshold}</small></td><td>{p.lowStock?<span className="stock-badge warning"><AlertTriangle size={12}/> Low stock</span>:<span className="stock-badge">In stock</span>}</td><td><div className="row-actions"><button className="icon-button" onClick={()=>void showHistory(p)} aria-label={`View stock history for ${p.productName}`} title="Stock history"><RefreshCw size={16}/></button><button className="icon-button" onClick={()=>{setStockProduct(p);setStockChange('');setStockNote('');}} aria-label={`Adjust stock for ${p.productName}`} title="Adjust stock"><ArrowDownUp size={16}/></button><button className="icon-button" onClick={()=>edit(p)} aria-label={`Edit ${p.productName}`}><Pencil size={16}/></button><button className="icon-button danger" onClick={()=>void remove(p)} aria-label={`Delete ${p.productName}`}><Trash2 size={16}/></button></div></td></tr>)}
      </tbody></table></div>}
    </div>
  </section>;
}
