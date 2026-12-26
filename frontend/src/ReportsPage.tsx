import { useCallback, useEffect, useState } from 'react';
import { BarChart3, RefreshCw } from 'lucide-react';

const API_BASE=import.meta.env.VITE_API_BASE_URL||'http://localhost:8080';
type Report={year:number;month:number;invoicedSales:number;expenses:number;estimatedProfit:number;amountReceived:number;outstandingAmount:number;invoiceCount:number;expenseCount:number};

export default function ReportsPage(){
 const now=new Date();
 const [period,setPeriod]=useState(now.toISOString().slice(0,7));
 const [report,setReport]=useState<Report|null>(null);
 const [busy,setBusy]=useState(false);
 const [error,setError]=useState('');
 const money=(v:number)=>new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR'}).format(v);
 const load=useCallback(async()=>{
  setBusy(true);setError('');
  try{
   const [year,month]=period.split('-');
   const response=await fetch(API_BASE+'/api/reports/profit-loss?year='+year+'&month='+Number(month),{headers:{Authorization:'Bearer '+(sessionStorage.getItem('prakash_one_token')||'')}});
   const data=await response.json();
   if(!response.ok)throw new Error(data.message||'Report could not be loaded.');
   setReport(data as Report);
  }catch(e){setError(e instanceof Error?e.message:'Report could not be loaded.');}
  finally{setBusy(false);}
 },[period]);
 useEffect(()=>{void load();},[load]);
 return <section className="customer-page">
  <div className="customer-toolbar"><div className="muted">Monthly business performance based on recorded invoices and expenses.</div><label className="report-period">Month <input type="month" value={period} onChange={e=>setPeriod(e.target.value)}/></label></div>
  {error&&<p className="customer-error" role="alert">{error}</p>}
  {busy&&!report&&<p className="muted">Loading report…</p>}
  {report&&<>
   <div className="report-grid">
    <article className="stat"><div className="stat-label">Invoiced sales <BarChart3 size={18}/></div><strong>{money(report.invoicedSales)}</strong><small>{report.invoiceCount} invoices</small></article>
    <article className="stat"><div className="stat-label">Recorded expenses</div><strong>{money(report.expenses)}</strong><small>{report.expenseCount} expense entries</small></article>
    <article className="stat"><div className="stat-label">Estimated profit</div><strong className={report.estimatedProfit<0?'report-loss':''}>{money(report.estimatedProfit)}</strong><small>Invoiced sales minus recorded expenses</small></article>
   </div>
   <div className="panel report-breakdown"><h2>Cash and receivables</h2><div><span>Payments received</span><b>{money(report.amountReceived)}</b></div><div><span>Outstanding invoices</span><b>{money(report.outstandingAmount)}</b></div><div><span>Selected period</span><b>{new Date(report.year,report.month-1,1).toLocaleDateString('en-IN',{month:'long',year:'numeric'})}</b></div></div>
  </>}
  <div className="report-footnote">This is an operational estimate, not a statutory accounting or tax statement. It uses invoice totals and expenses recorded in Prakash One; it does not include inventory cost, depreciation, or unrecorded transactions.</div>
  <button className="secondary" onClick={()=>void load()} disabled={busy}><RefreshCw size={15}/> {busy?'Refreshing…':'Refresh report'}</button>
 </section>;
}
