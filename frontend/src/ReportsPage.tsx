import { useCallback, useEffect, useState } from 'react';
import { BarChart3, Download, RefreshCw } from 'lucide-react';

const API_BASE=import.meta.env.VITE_API_BASE_URL||'https://prakash-one-api.onrender.com';
type CustomerRow={customerName:string;invoiceCount:number;sales:number;received:number;outstanding:number};
type Inventory={productCount:number;lowStockCount:number;outOfStockCount:number;totalUnits:number;purchaseValue:number;retailValue:number;potentialMargin:number};
type Report={year:number;month:number;invoicedSales:number;expenses:number;estimatedProfit:number;amountReceived:number;outstandingAmount:number;cgstCollected:number;sgstCollected:number;igstCollected:number;invoiceCount:number;expenseCount:number};

export default function ReportsPage(){
 const now=new Date();
 const localPeriod=now.getFullYear()+'-'+String(now.getMonth()+1).padStart(2,'0');
 const [period,setPeriod]=useState(localPeriod);
 const [report,setReport]=useState<Report|null>(null);
 const [customers,setCustomers]=useState<CustomerRow[]>([]);
 const [inventory,setInventory]=useState<Inventory|null>(null);
 const [busy,setBusy]=useState(false);
 const [error,setError]=useState('');
 const money=(v:number)=>new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR'}).format(v);
 const exportCsv=()=>{
  if(!report)return;
  const rows=[
   ['Metric','Amount (INR)'],
   ['Invoiced sales',report.invoicedSales],
   ['Recorded expenses',report.expenses],
   ['Estimated profit',report.estimatedProfit],
   ['Payments received',report.amountReceived],
   ['Outstanding amount',report.outstandingAmount],
   ['CGST collected',report.cgstCollected],
   ['SGST collected',report.sgstCollected],
   ['IGST collected',report.igstCollected],
   ['Invoice count',report.invoiceCount],
   ['Expense count',report.expenseCount],
   ['Customer sales rows',customers.length],
   ['Inventory purchase value',inventory?.purchaseValue??0],
   ['Inventory retail value',inventory?.retailValue??0],
   ['Potential inventory margin',inventory?.potentialMargin??0],
   ...customers.map(row=>['Customer: '+row.customerName+' | invoices: '+row.invoiceCount+' | received: '+row.received+' | due: '+row.outstanding,row.sales])
  ];
  const csv=rows.map(row=>row.map(value=>'"'+String(value).replace(/"/g,'""')+'"').join(',')).join('\r\n');
  const blob=new Blob(['\uFEFF'+csv],{type:'text/csv;charset=utf-8;'});
  const url=URL.createObjectURL(blob);const link=document.createElement('a');
  link.href=url;link.download='prakash-one-report-'+period+'.csv';link.click();URL.revokeObjectURL(url);
 };
 const load=useCallback(async()=>{
  setBusy(true);setError('');
  try{
   const [year,month]=period.split('-');
   const response=await fetch(API_BASE+'/api/reports/profit-loss?year='+year+'&month='+Number(month),{headers:{Authorization:'Bearer '+(sessionStorage.getItem('prakash_one_token')||'')}});
   const data=await response.json();
   if(!response.ok)throw new Error(data.message||'Report could not be loaded.');
   setReport(data as Report);
   const headers={Authorization:'Bearer '+(sessionStorage.getItem('prakash_one_token')||'')};
   const [customerResponse,inventoryResponse]=await Promise.all([
    fetch(API_BASE+'/api/reports/customer-sales?year='+year+'&month='+Number(month),{headers}),
    fetch(API_BASE+'/api/reports/inventory-valuation',{headers})
   ]);
   if(customerResponse.ok)setCustomers(await customerResponse.json() as CustomerRow[]);
   if(inventoryResponse.ok)setInventory(await inventoryResponse.json() as Inventory);
  }catch(e){setError(e instanceof Error?e.message:'Report could not be loaded.');}
  finally{setBusy(false);}
 },[period]);
 useEffect(()=>{void load();},[load]);
 return <section className="customer-page">
  <div className="customer-toolbar"><div className="muted">Monthly business performance based on recorded invoices and expenses.</div><div className="report-actions"><label className="report-period">Month <input type="month" value={period} onChange={e=>setPeriod(e.target.value)}/></label><button className="secondary" onClick={exportCsv} disabled={!report}><Download size={15}/> Export CSV</button></div></div>
  {error&&<p className="customer-error" role="alert">{error}</p>}
  {busy&&!report&&<p className="muted">Loading report…</p>}
  {report&&<>
   <div className="report-grid">
    <article className="stat"><div className="stat-label">Invoiced sales <BarChart3 size={18}/></div><strong>{money(report.invoicedSales)}</strong><small>{report.invoiceCount} invoices</small></article>
    <article className="stat"><div className="stat-label">Recorded expenses</div><strong>{money(report.expenses)}</strong><small>{report.expenseCount} expense entries</small></article>
    <article className="stat"><div className="stat-label">Estimated profit</div><strong className={report.estimatedProfit<0?'report-loss':''}>{money(report.estimatedProfit)}</strong><small>Invoiced sales minus recorded expenses</small></article>
   </div>
   <div className="panel report-breakdown"><h2>GST summary</h2><div><span>CGST</span><b>{money(report.cgstCollected)}</b></div><div><span>SGST</span><b>{money(report.sgstCollected)}</b></div><div><span>IGST</span><b>{money(report.igstCollected)}</b></div></div>\n   <div className="panel report-breakdown"><h2>Cash and receivables</h2><div><span>Payments received</span><b>{money(report.amountReceived)}</b></div><div><span>Outstanding invoices</span><b>{money(report.outstandingAmount)}</b></div><div><span>Selected period</span><b>{new Date(report.year,report.month-1,1).toLocaleDateString('en-IN',{month:'long',year:'numeric'})}</b></div></div>
  </>}

  {inventory&&<div className="panel report-breakdown"><h2>Inventory valuation</h2>
   <div><span>Products / units in stock</span><b>{inventory.productCount} / {inventory.totalUnits}</b></div>
   <div><span>Stock at purchase cost</span><b>{money(inventory.purchaseValue)}</b></div>
   <div><span>Potential retail value</span><b>{money(inventory.retailValue)}</b></div>
   <div><span>Potential stock margin</span><b>{money(inventory.potentialMargin)}</b></div>
   <div><span>Low stock / out of stock</span><b>{inventory.lowStockCount} / {inventory.outOfStockCount}</b></div>
   <small className="report-footnote">Valuation uses current stock multiplied by each product's saved purchase or selling price. Potential margin is not realized profit.</small>
  </div>}
  <div className="panel report-breakdown"><h2>Customer-wise sales</h2>
   {customers.length===0?<p className="muted">No customer sales for this month.</p>:<div className="table-scroll"><table className="customer-table"><thead><tr><th>Customer</th><th>Invoices</th><th>Sales</th><th>Received</th><th>Due</th></tr></thead><tbody>
    {customers.map((row,index)=><tr key={row.customerName+'-'+index}><td>{row.customerName}</td><td>{row.invoiceCount}</td><td>{money(row.sales)}</td><td>{money(row.received)}</td><td>{money(row.outstanding)}</td></tr>)}
   </tbody></table></div>}
  </div>
  <div className="report-footnote">This is an operational estimate, not a statutory accounting or tax statement. It uses invoice totals and expenses recorded in Prakash One; it does not include inventory cost, depreciation, or unrecorded transactions.</div>
  <button className="secondary" onClick={()=>void load()} disabled={busy}><RefreshCw size={15}/> {busy?'Refreshing…':'Refresh report'}</button>
 </section>;
}
