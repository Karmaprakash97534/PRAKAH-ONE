import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Plus, RefreshCw, Trash2, Wallet } from 'lucide-react';

const API_BASE = import.meta.env.VITE_API_BASE_URL || 'https://prakash-one-api.onrender.com';
type Expense = {id:number;category:string;description:string;amount:number;expenseDate:string;paymentMethod:string|null;createdAt:string};

export default function ExpensesPage() {
  const [items,setItems]=useState<Expense[]>([]);
  const [category,setCategory]=useState('Rent');
  const [description,setDescription]=useState('');
  const [amount,setAmount]=useState('');
  const today=new Date();
  const localToday=today.getFullYear()+'-'+String(today.getMonth()+1).padStart(2,'0')+'-'+String(today.getDate()).padStart(2,'0');
  const [expenseDate,setExpenseDate]=useState(localToday);
  const [paymentMethod,setPaymentMethod]=useState('UPI');
  const [busy,setBusy]=useState(false);
  const [error,setError]=useState('');
  const [showForm,setShowForm]=useState(false);
  const token=()=>sessionStorage.getItem('prakash_one_token')||'';
  const money=(value:number)=>new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR'}).format(value);

  const load=useCallback(async()=>{
    setError('');
    try {
      const response=await fetch(API_BASE+'/api/expenses',{headers:{Authorization:'Bearer '+token()}});
      const data=await response.json();
      if(!response.ok) throw new Error(data.message||'Expenses could not be loaded.');
      setItems(data as Expense[]);
    } catch(e) {setError(e instanceof Error?e.message:'Expenses could not be loaded.');}
  },[]);
  useEffect(()=>{void load();},[load]);

  async function createExpense(event:FormEvent<HTMLFormElement>) {
    event.preventDefault();setBusy(true);setError('');
    try {
      const response=await fetch(API_BASE+'/api/expenses',{method:'POST',headers:{'Content-Type':'application/json',Authorization:'Bearer '+token()},
        body:JSON.stringify({category,description,amount:Number(amount),expenseDate,paymentMethod})});
      const data=await response.json();
      if(!response.ok) throw new Error(data.message||'Expense could not be saved.');
      setItems(old=>[data as Expense,...old]);setDescription('');setAmount('');setShowForm(false);
    } catch(e) {setError(e instanceof Error?e.message:'Expense could not be saved.');}
    finally {setBusy(false);}
  }
  async function removeExpense(id:number) {
    if(!window.confirm('Delete this expense?')) return;
    setError('');
    try {
      const response=await fetch(API_BASE+'/api/expenses/'+id,{method:'DELETE',headers:{Authorization:'Bearer '+token()}});
      if(!response.ok) throw new Error('Expense could not be deleted.');
      setItems(old=>old.filter(item=>item.id!==id));
    } catch(e) {setError(e instanceof Error?e.message:'Expense could not be deleted.');}
  }

  const total=items.reduce((sum,item)=>sum+item.amount,0);
  return <section className="customer-page">
    <div className="customer-toolbar"><div className="muted">Record rent, salaries, utilities, travel and other business costs.</div>
      <button className="primary" onClick={()=>setShowForm(true)}><Plus size={17}/> Add expense</button></div>
    {error&&<p className="customer-error" role="alert">{error}</p>}
    <div className="stats"><article className="stat"><div className="stat-label">Total recorded expenses <Wallet size={18}/></div><strong>{money(total)}</strong><small>{items.length} expense entries</small></article></div>
    {showForm&&<form className="customer-form panel" onSubmit={createExpense}>
      <div className="form-title"><div><h2>Record business expense</h2><p className="muted">Add a cost to your business records.</p></div></div>
      <label>Category<select value={category} onChange={e=>setCategory(e.target.value)}>{['Rent','Salary','Utilities','Internet','Travel','Marketing','Office supplies','Maintenance','Other'].map(x=><option key={x}>{x}</option>)}</select></label>
      <label>Description<input required maxLength={180} value={description} onChange={e=>setDescription(e.target.value)} placeholder="e.g. December office rent"/></label>
      <div className="sale-tax-options"><label>Amount (₹)<input required type="number" min="0.01" step="0.01" value={amount} onChange={e=>setAmount(e.target.value)}/></label>
        <label>Date<input required type="date" value={expenseDate} onChange={e=>setExpenseDate(e.target.value)}/></label>
        <label>Payment method<select value={paymentMethod} onChange={e=>setPaymentMethod(e.target.value)}><option value="UPI">UPI</option><option value="CASH">Cash</option><option value="CARD">Card</option><option value="BANK_TRANSFER">Bank transfer</option></select></label></div>
      <div className="form-actions"><button type="button" className="secondary" onClick={()=>setShowForm(false)}>Cancel</button><button className="primary" disabled={busy}>{busy?'Saving…':'Save expense'}</button></div>
    </form>}
    <div className="panel customer-table-wrap"><div className="customer-summary"><b>Expense register</b><button className="icon-button" onClick={()=>void load()} aria-label="Refresh expenses"><RefreshCw size={16}/></button></div>
      {items.length===0?<div className="customer-empty"><Wallet size={30}/><b>No expenses recorded</b><span>Add your first business expense to start tracking costs.</span></div>:
      <div className="table-scroll"><table className="customer-table"><thead><tr><th>Date</th><th>Category</th><th>Description</th><th>Method</th><th>Amount</th><th></th></tr></thead><tbody>
        {items.map(item=><tr key={item.id}><td>{new Date(item.expenseDate+'T00:00:00').toLocaleDateString('en-IN')}</td><td>{item.category}</td><td>{item.description}</td><td>{item.paymentMethod?.replace('_',' ')||'—'}</td><td><b>{money(item.amount)}</b></td><td><button className="icon-button danger" onClick={()=>void removeExpense(item.id)} aria-label={'Delete '+item.description}><Trash2 size={16}/></button></td></tr>)}
      </tbody></table></div>}
    </div>
  </section>;
}
