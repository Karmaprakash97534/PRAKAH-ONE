import { FormEvent, useEffect, useState } from 'react';
import CustomersPage from './CustomersPage';
import ProductsPage from './ProductsPage';
import SalesPage from './SalesPage';
import BusinessSettingsPage from './BusinessSettingsPage';
import ExpensesPage from './ExpensesPage';
import ReportsPage from './ReportsPage';
import TeamPage from './TeamPage';
import { Activity, ArrowUpRight, Boxes, LayoutDashboard, LogOut, Menu, Package, Search, Settings, ShoppingCart, Users, UserPlus, Wallet, X } from 'lucide-react';

type Page = 'Dashboard' | 'Customers' | 'Products & Stock' | 'Sales' | 'Expenses' | 'Reports' | 'Team' | 'Settings';
type AuthMode = 'login' | 'register';
type DashboardData = { customerCount:number; productCount:number; invoiceCount:number; lowStockCount:number; unitsInStock:number; monthToDateSales:number; recentSales:{id:number;invoiceNumber:string;customerName:string;total:number;createdAt:string;status:string}[] };
const API_BASE = (import.meta.env.VITE_API_BASE_URL || 'https://prakash-one-api.onrender.com').replace(/\/+$/, '');
const nav: { label: Page; icon: typeof LayoutDashboard }[] = [
  { label: 'Dashboard', icon: LayoutDashboard },
  { label: 'Customers', icon: Users },
  { label: 'Products & Stock', icon: Package },
  { label: 'Sales', icon: ShoppingCart },
  { label: 'Expenses', icon: Wallet },
  { label: 'Reports', icon: Activity },
  { label: 'Team', icon: UserPlus },
];
const stats: { label: string; value: string; icon: typeof ShoppingCart }[] = [
  { label: 'Total sales', value: '₹0.00', icon: ShoppingCart },
  { label: 'Customers', value: '0', icon: Users },
  { label: 'Products', value: '0', icon: Package },
  { label: 'Orders', value: '0', icon: Activity },
];

export default function App() {
  const [page, setPage] = useState<Page>('Dashboard');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [ownerName, setOwnerName] = useState('');
  const [businessName, setBusinessName] = useState('');
  const [mode, setMode] = useState<AuthMode>('login');
  const [authError, setAuthError] = useState('');
  const [busy, setBusy] = useState(false);
  const [signedIn, setSignedIn] = useState(Boolean(sessionStorage.getItem('prakash_one_token')));
  const [currentRole, setCurrentRole] = useState(sessionStorage.getItem('prakash_one_role') || 'OWNER');
  const [menu, setMenu] = useState(false);
  const [dashboardData, setDashboardData] = useState<DashboardData | null>(null);
  const [dashboardError, setDashboardError] = useState('');
  const inviteToken = new URLSearchParams(window.location.search).get('invite') || '';
  const [inviteName, setInviteName] = useState('');
  const [invitePassword, setInvitePassword] = useState('');

  useEffect(() => {
    if (!signedIn) return;
    const token = sessionStorage.getItem('prakash_one_token');
    fetch(API_BASE + '/api/auth/me', { headers:{Authorization:'Bearer '+token} }).then(r=>r.ok?r.json():null).then(user=>{if(user?.role){setCurrentRole(user.role);sessionStorage.setItem('prakash_one_role',user.role);}}).catch(()=>{});
    fetch(API_BASE + '/api/dashboard', { headers: { Authorization: 'Bearer ' + token } })
      .then(async response => { const data = await response.json(); if (!response.ok) throw new Error(data.message || 'Dashboard could not be loaded.'); return data as DashboardData; })
      .then(setDashboardData)
      .catch(error => setDashboardError(error instanceof Error ? error.message : 'Dashboard could not be loaded.'));
  }, [signedIn]);

  async function acceptInvite(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setBusy(true); setAuthError('');
    try {
      const response = await fetch(API_BASE + '/api/team/accept', { method:'POST', headers:{'Content-Type':'application/json'}, body:JSON.stringify({token:inviteToken,ownerName:inviteName,password:invitePassword}) });
      const data = await response.json();
      if (!response.ok) throw new Error(data.message || 'Invitation could not be accepted.');
      sessionStorage.setItem('prakash_one_token', data.accessToken);
      sessionStorage.setItem('prakash_one_role', data.user.role);
      setCurrentRole(data.user.role);
      window.history.replaceState({}, '', window.location.pathname);
      setSignedIn(true); setInvitePassword('');
    } catch (error) { setAuthError(error instanceof Error ? error.message : 'Unable to accept invitation.'); }
    finally { setBusy(false); }
  }

  async function submitAuth(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    setAuthError('');
    try {
      const response = await fetch(`${API_BASE}/api/auth/${mode === 'register' ? 'register' : 'login'}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(mode === 'register'
          ? { ownerName, businessName, email, password }
          : { email, password }),
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.message || 'Unable to sign in. Please check your details.');
      sessionStorage.setItem('prakash_one_token', data.accessToken);
      sessionStorage.setItem('prakash_one_role', data.user.role);
      setCurrentRole(data.user.role);
      setSignedIn(true);
      setPassword('');
    } catch (error) {
      setAuthError(error instanceof Error ? error.message : 'Could not connect to the Prakash One API.');
    } finally {
      setBusy(false);
    }
  }

  function signOut() {
    sessionStorage.removeItem('prakash_one_token');
    sessionStorage.removeItem('prakash_one_role');
    setCurrentRole('OWNER');
    setSignedIn(false);
    setPassword('');
  }

  if (!signedIn && inviteToken) return <main className="login-wrap"><form className="login-card" onSubmit={acceptInvite}>
    <div className="logo">P<span>1</span></div><p className="eyebrow">JOIN A BUSINESS WORKSPACE</p><h1>Accept your invitation</h1><p className="muted">Create your team account to access the invited business.</p>
    <label htmlFor="inviteName">Your name</label><input id="inviteName" required maxLength={120} value={inviteName} onChange={e=>setInviteName(e.target.value)} placeholder="Your full name" />
    <label htmlFor="invitePassword">Create password</label><input id="invitePassword" type="password" required minLength={8} maxLength={72} value={invitePassword} onChange={e=>setInvitePassword(e.target.value)} placeholder="At least 8 characters" />
    {authError && <p className="note" role="alert">{authError}</p>}
    <button className="primary full" disabled={busy}>{busy?'Accepting…':'Accept invitation'}</button>
  </form></main>;

  if (!signedIn) return <main className="login-wrap"><form className="login-card" onSubmit={submitAuth}>
    <div className="logo">P<span>1</span></div><p className="eyebrow">BUSINESS MANAGEMENT, SIMPLIFIED</p>
    <h1>{mode === 'register' ? 'Create your workspace' : 'Welcome to Prakash One'}</h1>
    <p className="muted">{mode === 'register' ? 'Register your business to get started.' : 'Sign in to manage your business.'}</p>
    {mode === 'register' && <>
      <label htmlFor="ownerName">Your name</label><input id="ownerName" required maxLength={120} placeholder="Your full name" value={ownerName} onChange={e => setOwnerName(e.target.value)} />
      <label htmlFor="businessName">Business name</label><input id="businessName" required maxLength={150} placeholder="Your business name" value={businessName} onChange={e => setBusinessName(e.target.value)} />
    </>}
    <label htmlFor="email">Email address</label><input id="email" type="email" required placeholder="you@company.com" value={email} onChange={e => setEmail(e.target.value)} />
    <label htmlFor="password">Password</label><input id="password" type="password" required minLength={mode === 'register' ? 8 : 1} maxLength={72} autoComplete={mode === 'register' ? 'new-password' : 'current-password'} placeholder={mode === 'register' ? 'At least 8 characters' : 'Your password'} value={password} onChange={e => setPassword(e.target.value)} />
    {authError && <p className="note" role="alert">{authError}</p>}
    <button className="primary full" disabled={busy}>{busy ? 'Please wait…' : mode === 'register' ? 'Create account' : 'Sign in'}</button>
    <p className="note">{mode === 'register' ? 'Your password is securely hashed by the API.' : 'Your account is protected with password hashing and token-based sign-in.'}</p>
    <button type="button" className="secondary full" onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setAuthError(''); }}>
      {mode === 'login' ? 'New here? Create a business account' : 'Already registered? Sign in'}
    </button>
  </form></main>;

  const current = nav.find(n => n.label === page) ?? { label: page, icon: Settings };
  const money = (amount:number) => new Intl.NumberFormat('en-IN', { style:'currency', currency:'INR', maximumFractionDigits:2 }).format(amount);
  const dashboardStats = [
    { label:'Sales this month', value:money(dashboardData?.monthToDateSales ?? 0), icon:ShoppingCart, note:'Month-to-date completed sales' },
    { label:'Customers', value:String(dashboardData?.customerCount ?? 0), icon:Users, note:'Customers in your account' },
    { label:'Products', value:String(dashboardData?.productCount ?? 0), icon:Package, note:(dashboardData?.unitsInStock ?? 0) + ' units in stock' },
    { label:'Invoices', value:String(dashboardData?.invoiceCount ?? 0), icon:Activity, note:(dashboardData?.lowStockCount ?? 0) + ' products low on stock' },
  ];
  return <div className="shell">
    <aside className={menu ? 'sidebar open' : 'sidebar'}>
      <div className="brand"><div className="logo mini">P<span>1</span></div><b>Prakash One</b><button className="close mobile" onClick={() => setMenu(false)}><X size={18}/></button></div>
      <p className="nav-title">WORKSPACE</p>
      {nav.filter(item => item.label !== 'Team' || currentRole !== 'EMPLOYEE').map(item => { const Icon = item.icon; return <button key={item.label} className={page === item.label ? 'nav active' : 'nav'} onClick={() => { setPage(item.label); setMenu(false); }}><Icon size={18}/>{item.label}</button>; })}
      <div className="bottom"><button className={page === 'Settings' ? 'nav active' : 'nav'} onClick={() => setPage('Settings')}><Settings size={18}/>Settings</button><button className="nav" onClick={signOut}><LogOut size={18}/>Sign out</button></div>
    </aside>
    {menu && <button className="scrim" onClick={() => setMenu(false)} aria-label="Close navigation"/>}
    <main className="main">
      <header className="top"><button className="mobile menu-btn" onClick={() => setMenu(true)}><Menu size={20}/></button><span>Workspace / {page}</span><div className="top-right"><Search size={18}/><div className="avatar">P</div></div></header>
      <section className="content">
        <div className="heading"><div><p className="eyebrow">YOUR BUSINESS AT A GLANCE</p><h1>{page === 'Dashboard' ? 'Good evening 👋' : page}</h1><p className="muted">Here is what is happening with your business today.</p></div><button className="primary" onClick={() => setPage('Products & Stock')}><Boxes size={17}/> Explore products</button></div>
        {page === 'Settings' ? <BusinessSettingsPage /> : page === 'Expenses' ? <ExpensesPage /> : page === 'Reports' ? <ReportsPage /> : page === 'Team' ? <TeamPage /> : page === 'Customers' ? <CustomersPage /> : page === 'Products & Stock' ? <ProductsPage /> : page === 'Sales' ? <SalesPage /> : page === 'Dashboard' ? <>
          <div className="stats">
            {dashboardStats.map(({label,value,icon:Icon,note}) => <article className="stat" key={label}><div className="stat-label">{label} <Icon size={18}/></div><strong>{value}</strong><small>{note}</small></article>)}
          </div>
          <div className="columns"><section className="panel"><h2>Recent sales</h2><p className="muted">Your latest invoices from this business account.</p>{dashboardError ? <p className="note" role="alert">{dashboardError}</p> : dashboardData?.recentSales.length ? <div className="recent-sales">{dashboardData.recentSales.map(sale => <div className="recent-sale" key={sale.id}><div><b>{sale.invoiceNumber}</b><small>{sale.customerName} · {new Date(sale.createdAt).toLocaleDateString('en-IN')}</small></div><strong>{money(sale.total)}</strong></div>)}</div> : <div className="empty"><Activity size={28}/><b>No sales data yet</b><span>Add your first sale to start tracking performance.</span></div>}</section>
          <section className="panel"><h2>Quick actions</h2><p className="muted">Get started with your workspace.</p>{nav.filter(item=>item.label!=='Team'||currentRole!=='EMPLOYEE').slice(1).map(({label,icon:Icon}) => <button className="quick" key={label} onClick={() => setPage(label)}><Icon size={18}/><span>{label}</span><ArrowUpRight size={16}/></button>)}</section></div>
        </> : <section className="panel placeholder"><current.icon size={30}/><h2>{page}</h2><p className="muted">Workspace module.</p><button className="secondary" onClick={() => setPage('Dashboard')}>Back to dashboard</button></section>}
        <footer>© 2026 Prakash One <span>Built for growing businesses</span></footer>
      </section>
    </main>
  </div>;
}
