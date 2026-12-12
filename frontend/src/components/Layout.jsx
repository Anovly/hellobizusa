import React, { useState } from 'react';
import { Link, NavLink, navigate, useLocation } from '../lib/router.jsx';
import { useAuth } from '../lib/auth.jsx';
import { usePlace } from '../lib/place.jsx';
import { placeName } from '../data/states.js';
import PlacePicker from './PlacePicker.jsx';

export function Brand() {
  const p = usePlace();
  return (
    <Link to="/" className="navbar-brand brand brand-wrap" aria-label={`Hello${placeName(p.state, p.city)} home`}>
      <img src="/brand/hb-logo.png" alt="" className="brand-logo" width="48" height="33" />
      <span>
        Hello<span className="place text-sun">{placeName(p.state, p.city)}</span>
        <span className="by">by HelloBizUSA</span>
      </span>
    </Link>
  );
}

function SearchBox({ className = '' }) {
  const { query } = useLocation();
  const [q, setQ] = useState(query.get('q') || '');
  return (
    <form role="search" className={`input-group nav-search ${className}`} onSubmit={e => { e.preventDefault(); navigate('/directory/all' + (q ? '?q=' + encodeURIComponent(q) : '')); }}>
      <input className="form-control" type="search" placeholder="Tacos, salon, plumber, coach…" aria-label="Search businesses" value={q} onChange={e => setQ(e.target.value)} />
      <button className="btn btn-sun" aria-label="Search"><i className="bi bi-search" /></button>
    </form>
  );
}

function AccountMenu() {
  const { user, isAdmin, logout } = useAuth();
  if (!user) return (
    <div className="d-flex gap-2">
      <Link to="/login" className="btn btn-sm btn-outline-sun text-nowrap">Sign in</Link>
      <Link to="/register" className="btn btn-sm btn-sun d-none d-sm-inline-block text-nowrap">List your business</Link>
    </div>
  );
  return (
    <div className="d-flex gap-2 align-items-center">
      <Link to={isAdmin ? '/admin' : '/portal'} className="btn btn-sm btn-sun text-nowrap"><i className="bi bi-person-circle me-1" />{isAdmin ? 'Admin' : 'My portal'}</Link>
      <button className="btn btn-sm btn-light text-nowrap" aria-label="Sign out" onClick={() => { logout(); navigate('/'); }}><i className="bi bi-box-arrow-right" /><span className="d-none d-sm-inline ms-1">Sign out</span></button>
    </div>
  );
}

export function SideLinks({ onNavigate }) {
  const p = usePlace();
  const L = ({ to, icon, children, count }) => (
    <NavLink to={to} exact className="side-link" onClick={onNavigate}><i className={`bi ${icon}`} />{children}{count != null && <span className="count">{count}</span>}</NavLink>
  );
  return (
    <>
      <div className="side-sub">Exploring {placeName(p.state, p.city)}</div>
      <L to="/" icon="bi-house-door-fill">Home</L>
      <div className="side-label">Directories</div>
      <L to="/directory/all" icon="bi-shop">Small businesses</L>
      <L to="/directory/women" icon="bi-gender-female">Women-owned</L>
      <L to="/directory/diverse" icon="bi-people-fill">Diverse-owned</L>
      {/* Online coaching & training: hidden for now
      <L to="/directory/online" icon="bi-laptop">Online coaching &amp; training</L> */}
      <L to="/ai" icon="bi-stars">Ask the AI guide</L>
      <div className="side-label">For businesses</div>
      <L to="/website-development" icon="bi-window-sidebar">Website development</L>
      <L to="/pricing" icon="bi-tags-fill">Our Solutions</L>
      <L to="/list-your-business" icon="bi-plus-circle-fill">Add Your Business</L>
      <L to="/contact" icon="bi-chat-dots-fill">Contact us</L>
      <div className="side-label">More from us</div>
      <a className="side-link ext" href="https://anovly.com" target="_blank" rel="noopener noreferrer" title="AI-powered wellbeing for business owners and teams" onClick={onNavigate}>
        <i className="bi bi-flower1" />Owner Wellbeing (Anovly)<span className="tag-new">New <i className="bi bi-box-arrow-up-right" aria-hidden="true" /></span>
        <span className="visually-hidden"> (opens anovly.com in a new tab)</span>
      </a>
      <span className="side-link soon"><i className="bi bi-mortarboard" />Coaching &amp; Courses<span className="tag-soon">Soon</span></span>
      {/* Hidden until ready (uncomment as each one launches):
      <span className="side-link soon"><i className="bi bi-shield-exclamation" />Info Hub: spam alerts, news &amp; tips<span className="tag-soon">Soon</span></span>
      <span className="side-link soon"><i className="bi bi-flag" />Veteran-owned<span className="tag-soon">Soon</span></span>
      */}
      <div className="side-cta">
        <div className="fw-bold mb-1">Own a business?</div>
        <p className="mb-2">List it free and get your AI Visibility Score.</p>
        <Link to="/list-your-business" className="btn btn-sm btn-sun w-100" onClick={onNavigate}>Get started</Link>
      </div>
    </>
  );
}

export function TopNav() {
  const [open, setOpen] = useState(false);
  const p = usePlace();
  return (
    <>
      <div className="topbar py-1 d-none d-md-block">
        <div className="container-fluid px-3 d-flex justify-content-between">
          <span><i className="bi bi-patch-check-fill text-gold me-1" />
            {p.stats ? <><b>{p.stats.registeredBusinesses}</b> registered businesses · <b>{p.stats.reviews}</b> ratings</> : 'Real local businesses, verified by our team'}
          </span>
          <span><Link to="/contact"><i className="bi bi-chat-dots me-1" />Contact us</Link></span>
        </div>
      </div>
      <nav className="navbar navbar-light bg-white sticky-top">
        <div className="container-fluid px-3 gap-2 flex-nowrap">
          <button className="btn btn-light d-lg-none" aria-label="Open menu" onClick={() => setOpen(true)}><i className="bi bi-list fs-5" /></button>
          <Brand />
          <div className="d-none d-xl-block"><PlacePicker compact /></div>
          <SearchBox className="d-none d-md-flex flex-grow-1 mx-2" />
          <AccountMenu />
        </div>
      </nav>
      {open && (
        <div className="hb-drawer" role="dialog" aria-modal="true" aria-label="Menu" onClick={e => e.target === e.currentTarget && setOpen(false)}>
          <div className="hb-drawer-panel">
            <div className="d-flex justify-content-between align-items-center mb-2">
              <Brand /><button className="btn-close" aria-label="Close menu" onClick={() => setOpen(false)} />
            </div>
            <div className="mb-3"><PlacePicker /></div>
            <SearchBox className="mb-3" />
            <SideLinks onNavigate={() => setOpen(false)} />
          </div>
        </div>
      )}
    </>
  );
}

/** Phone tab bar: the main places one thumb-tap away. */
export function BottomNav() {
  const { user, isAdmin } = useAuth();
  const T = ({ to, icon, label, exact }) => (
    <NavLink to={to} exact={exact} className="tab"><i className={`bi ${icon}`} aria-hidden="true" /><span>{label}</span></NavLink>
  );
  return (
    <nav className="bottom-nav d-lg-none" aria-label="Main">
      <T to="/" exact icon="bi-house-door" label="Home" />
      <T to="/directory/all" icon="bi-search" label="Search" />
      <T to="/ai" icon="bi-stars" label="Ask AI" />
      <T to="/list-your-business" icon="bi-plus-circle" label="List free" />
      <T to={user ? (isAdmin ? '/admin' : '/portal') : '/login'} icon="bi-person" label={user ? 'Account' : 'Sign in'} />
    </nav>
  );
}

export function SideNav() {
  return <aside className="sidenav sidenav-desktop" aria-label="Sections"><div className="mb-3 d-xl-none"><PlacePicker /></div><SideLinks /></aside>;
}

export function Footer() {
  return (
    <footer className="pt-5 pb-4 mt-5">
      <div className="container">
        <div className="row g-4">
          <div className="col-lg-4">
            <div className="footer-brand d-flex align-items-center gap-2"><span className="footer-logo"><img src="/brand/hb-logo.png" alt="" width="40" height="28" /></span>Hello<span className="text-gold">BizUSA</span></div>
            <p className="small mt-2">A friendly directory of real local businesses, with a special place for women-owned, diverse-owned and Habesha-owned businesses.</p>
          </div>
          <div className="col-6 col-lg-2"><h4>Explore</h4><ul className="list-unstyled small">
            <li><Link to="/directory/all">Small businesses</Link></li><li><Link to="/directory/women">Women-owned</Link></li>
            <li><Link to="/directory/diverse">Diverse-owned</Link></li>{/* <li><Link to="/directory/online">Online coaching</Link></li> */}</ul></div>
          <div className="col-6 col-lg-2"><h4>Business</h4><ul className="list-unstyled small">
            <li><Link to="/website-development">Website development</Link></li><li><Link to="/list-your-business">List free</Link></li>
            <li><Link to="/pricing">Pricing</Link></li><li><Link to="/portal">Owner portal</Link></li></ul></div>
          <div className="col-6 col-lg-2"><h4>Company</h4><ul className="list-unstyled small">
            <li><Link to="/contact">Contact us</Link></li><li><Link to="/admin/login">Team sign-in</Link></li></ul></div>
          <div className="col-6 col-lg-2"><h4>More from us</h4><ul className="list-unstyled small">
            <li><a href="https://anovly.com" target="_blank" rel="noopener noreferrer">Owner Wellbeing (Anovly) ↗</a></li></ul></div>
        </div>
        <hr className="border-secondary" />
        <p className="small mb-0">© {new Date().getFullYear()} HelloBizUSA by Cofnets. Listings marked "Listed from public sources" were added by our team from the source shown on the business page; owners can claim and update them.</p>
      </div>
    </footer>
  );
}
