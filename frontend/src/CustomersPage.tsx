import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Plus, Search, Pencil, Trash2, X, Users, RefreshCw } from 'lucide-react';

const API_BASE = import.meta.env.VITE_API_BASE_URL || 'https://prakash-one-api.onrender.com';
type Customer = { id: number; customerName: string; email: string | null; phone: string | null; address: string | null; createdAt: string };
type Draft = { customerName: string; email: string; phone: string; address: string };
const emptyDraft: Draft = { customerName: '', email: '', phone: '', address: '' };

export default function CustomersPage() {
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [search, setSearch] = useState('');
  const [draft, setDraft] = useState<Draft>(emptyDraft);
  const [editing, setEditing] = useState<number | null>(null);
  const [showForm, setShowForm] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const request = useCallback(async (path: string, options: RequestInit = {}) => {
    const token = sessionStorage.getItem('prakash_one_token');
    const response = await fetch(`${API_BASE}${path}`, {
      ...options,
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}`, ...options.headers },
    });
    if (response.status === 204) return null;
    const data = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(data.message || data.detail || 'Request failed. Please try again.');
    return data;
  }, []);

  const loadCustomers = useCallback(async () => {
    setBusy(true); setError('');
    try {
      const query = search.trim() ? `?search=${encodeURIComponent(search.trim())}` : '';
      setCustomers(await request(`/api/customers${query}`) as Customer[]);
    } catch (e) { setError(e instanceof Error ? e.message : 'Unable to load customers.'); }
    finally { setBusy(false); }
  }, [request, search]);

  useEffect(() => { const timer = window.setTimeout(() => { void loadCustomers(); }, 250); return () => window.clearTimeout(timer); }, [loadCustomers]);

  function startEdit(customer: Customer) {
    setEditing(customer.id);
    setDraft({ customerName: customer.customerName, email: customer.email || '', phone: customer.phone || '', address: customer.address || '' });
    setShowForm(true);
  }

  async function saveCustomer(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setBusy(true); setError('');
    try {
      await request(editing ? `/api/customers/${editing}` : '/api/customers', {
        method: editing ? 'PUT' : 'POST', body: JSON.stringify(draft),
      });
      setDraft(emptyDraft); setEditing(null); setShowForm(false); await loadCustomers();
    } catch (e) { setError(e instanceof Error ? e.message : 'Unable to save customer.'); }
    finally { setBusy(false); }
  }

  async function deleteCustomer(customer: Customer) {
    if (!window.confirm(`Delete ${customer.customerName}?`)) return;
    setBusy(true); setError('');
    try { await request(`/api/customers/${customer.id}`, { method: 'DELETE' }); await loadCustomers(); }
    catch (e) { setError(e instanceof Error ? e.message : 'Unable to delete customer.'); }
    finally { setBusy(false); }
  }

  function closeForm() { setShowForm(false); setEditing(null); setDraft(emptyDraft); }

  return <section className="customer-page">
    <div className="customer-toolbar">
      <div className="customer-search"><Search size={17}/><input aria-label="Search customers" placeholder="Search by customer name..." value={search} onChange={e => setSearch(e.target.value)}/></div>
      <button className="primary" onClick={() => { setEditing(null); setDraft(emptyDraft); setShowForm(true); }}><Plus size={17}/> Add customer</button>
    </div>
    {error && <p className="customer-error" role="alert">{error}</p>}
    {showForm && <form className="customer-form panel" onSubmit={saveCustomer}>
      <div className="form-title"><div><h2>{editing ? 'Edit customer' : 'Add new customer'}</h2><p className="muted">Customer details are saved securely to your business account.</p></div><button type="button" className="icon-button" onClick={closeForm} aria-label="Close form"><X size={18}/></button></div>
      <div className="form-grid">
        <label>Customer name *<input required maxLength={150} value={draft.customerName} onChange={e => setDraft({...draft, customerName:e.target.value})} placeholder="e.g. Rahul Sharma"/></label>
        <label>Email<input type="email" maxLength={255} value={draft.email} onChange={e => setDraft({...draft, email:e.target.value})} placeholder="customer@email.com"/></label>
        <label>Phone<input maxLength={20} value={draft.phone} onChange={e => setDraft({...draft, phone:e.target.value})} placeholder="+91 98765 43210"/></label>
        <label>Address<textarea maxLength={5000} rows={2} value={draft.address} onChange={e => setDraft({...draft, address:e.target.value})} placeholder="Customer address"/></label>
      </div>
      <div className="form-actions"><button type="button" className="secondary" onClick={closeForm}>Cancel</button><button className="primary" disabled={busy}>{busy ? 'Saving...' : editing ? 'Update customer' : 'Save customer'}</button></div>
    </form>}
    <div className="customer-summary"><div><b>{customers.length}</b><span> {customers.length === 1 ? 'customer' : 'customers'}</span></div><button className="icon-button" onClick={() => void loadCustomers()} aria-label="Refresh customers"><RefreshCw size={16}/></button></div>
    <div className="panel customer-table-wrap">
      {busy && customers.length === 0 ? <div className="customer-empty">Loading customers...</div> : customers.length === 0 ? <div className="customer-empty"><Users size={32}/><b>{search ? 'No matching customers' : 'No customers yet'}</b><span>{search ? 'Try another name.' : 'Add your first customer to start building your customer list.'}</span>{!search && <button className="primary" onClick={() => setShowForm(true)}><Plus size={16}/> Add first customer</button>}</div> :
      <div className="table-scroll"><table className="customer-table"><thead><tr><th>Customer</th><th>Phone</th><th>Email</th><th>Address</th><th>Actions</th></tr></thead><tbody>
        {customers.map(c => <tr key={c.id}><td><b>{c.customerName}</b><small>Added {new Date(c.createdAt).toLocaleDateString()}</small></td><td>{c.phone || '—'}</td><td>{c.email || '—'}</td><td className="address-cell">{c.address || '—'}</td><td><div className="row-actions"><button className="icon-button" onClick={() => startEdit(c)} aria-label={`Edit ${c.customerName}`}><Pencil size={16}/></button><button className="icon-button danger" onClick={() => void deleteCustomer(c)} aria-label={`Delete ${c.customerName}`}><Trash2 size={16}/></button></div></td></tr>)}
      </tbody></table></div>}
    </div>
  </section>;
}
