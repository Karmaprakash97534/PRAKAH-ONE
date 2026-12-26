import { useState } from 'react';
import { Activity, ArrowUpRight, Boxes, LayoutDashboard, LogOut, Menu, Package, Search, Settings, ShoppingCart, Users, X } from 'lucide-react';

type Page = 'Dashboard' | 'Customers' | 'Products & Stock' | 'Sales';
const nav: { label: Page; icon: typeof LayoutDashboard }[] = [
  { label: 'Dashboard', icon: LayoutDashboard },
  { label: 'Customers', icon: Users },
  { label: 'Products & Stock', icon: Package },
  { label: 'Sales', icon: ShoppingCart },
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
  const [signedIn, setSignedIn] = useState(false);
  const [menu, setMenu] = useState(false);

  if (!signedIn) return <main className="login-wrap"><form className="login-card" onSubmit={e => { e.preventDefault(); if (email.trim()) setSignedIn(true); }}>
    <div className="logo">P<span>1</span></div><p className="eyebrow">BUSINESS MANAGEMENT, SIMPLIFIED</p>
    <h1>Welcome to Prakash One</h1><p className="muted">Your business workspace starts here.</p>
    <label htmlFor="email">Email address</label><input id="email" type="email" required placeholder="you@company.com" value={email} onChange={e => setEmail(e.target.value)} />
    <button className="primary full">Open demo dashboard</button>
    <p className="note">Demo preview only. This sign-in screen is not connected to real authentication yet. Never enter a real password here.</p>
  </form></main>;

  const current = nav.find(n => n.label === page)!;
  return <div className="shell">
    <aside className={menu ? 'sidebar open' : 'sidebar'}>
      <div className="brand"><div className="logo mini">P<span>1</span></div><b>Prakash One</b><button className="close mobile" onClick={() => setMenu(false)}><X size={18}/></button></div>
      <p className="nav-title">WORKSPACE</p>
      {nav.map(item => { const Icon = item.icon; return <button key={item.label} className={page === item.label ? 'nav active' : 'nav'} onClick={() => { setPage(item.label); setMenu(false); }}><Icon size={18}/>{item.label}</button>; })}
      <div className="bottom"><button className="nav"><Settings size={18}/>Settings</button><button className="nav" onClick={() => setSignedIn(false)}><LogOut size={18}/>Sign out</button></div>
    </aside>
    {menu && <button className="scrim" onClick={() => setMenu(false)} aria-label="Close navigation"/>}
    <main className="main">
      <header className="top"><button className="mobile menu-btn" onClick={() => setMenu(true)}><Menu size={20}/></button><span>Workspace / {page}</span><div className="top-right"><Search size={18}/><div className="avatar">P</div></div></header>
      <section className="content">
        <div className="heading"><div><p className="eyebrow">YOUR BUSINESS AT A GLANCE</p><h1>{page === 'Dashboard' ? 'Good evening 👋' : page}</h1><p className="muted">Here is what is happening with your business today.</p></div><button className="primary" onClick={() => setPage('Products & Stock')}><Boxes size={17}/> Explore products</button></div>
        {page === 'Dashboard' ? <>
          <div className="stats">
            {stats.map(({label,value,icon:Icon}) => <article className="stat" key={label}><div className="stat-label">{label} <Icon size={18}/></div><strong>{value}</strong><small>Demo data — no records yet</small></article>)}
          </div>
          <div className="columns"><section className="panel"><h2>Sales overview</h2><p className="muted">Your sales activity will appear here.</p><div className="empty"><Activity size={28}/><b>No sales data yet</b><span>Add your first sale to start tracking performance.</span></div></section>
          <section className="panel"><h2>Quick actions</h2><p className="muted">Get started with your workspace.</p>{nav.slice(1).map(({label,icon:Icon}) => <button className="quick" key={label} onClick={() => setPage(label)}><Icon size={18}/><span>{label}</span><ArrowUpRight size={16}/></button>)}</section></div>
        </> : <section className="panel placeholder"><current.icon size={30}/><h2>{page}</h2><p className="muted">This module is planned for the MVP. Next we will connect it to the Java Spring Boot API and database.</p><button className="secondary" onClick={() => setPage('Dashboard')}>Back to dashboard</button></section>}
        <footer>© 2026 Prakash One <span>Built for growing businesses</span></footer>
      </section>
    </main>
  </div>;
}