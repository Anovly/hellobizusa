import React, { useEffect, useState } from 'react';
import BusinessCard from '../components/BusinessCard.jsx';
import { Link, navigate } from '../lib/router.jsx';
import { usePlace } from '../lib/place.jsx';
import { api } from '../lib/api.js';
import { STATES, placeName, photoUrl, flagUrl } from '../data/states.js';
import { skyline, RIDGES } from '../lib/skyline.js';
import { isHoliday } from '../lib/season.js';
import { HolidayGarland, HolidayOrnaments } from '../components/HolidayDecor.jsx';
import { useTitle } from '../lib/format.js';

export const CATEGORY_ICONS = {
  'Restaurants': 'bi-egg-fried', 'Cafés & Coffee': 'bi-cup-hot', 'Bakeries & Desserts': 'bi-cake2', 'Bars & Breweries': 'bi-cup-straw',
  'Markets': 'bi-basket', 'Shops & Retail': 'bi-bag', 'Home Services': 'bi-tools', 'Health & Beauty': 'bi-scissors',
  'Automotive': 'bi-car-front', 'Professional': 'bi-briefcase', 'Hotels & Stays': 'bi-building', 'Online coaching & courses': 'bi-laptop',
};
const FEATURED = ['AZ', 'NY', 'CO', 'TX', 'DC'];                       // shown first
const MORE_STATES = ['GA', 'WA', 'CA', 'NC', 'NJ', 'MA', 'DE', 'AL'];   // behind "Show more"

const greeting = () => { const h = new Date().getHours(); return h < 12 ? 'Good morning' : h < 18 ? 'Good afternoon' : 'Good evening'; };

function SearchBar() {
  const [q, setQ] = useState('');
  return (
    <form className="home-search" role="search" onSubmit={e => { e.preventDefault(); navigate('/directory/all' + (q ? `?q=${encodeURIComponent(q)}` : '')); }}>
      <i className="bi bi-search" aria-hidden="true" />
      <input type="search" placeholder="Search or ask anything" aria-label="Search businesses" value={q} onChange={e => setQ(e.target.value)} />
      <button className="btn btn-sun" aria-label="Search"><i className="bi bi-arrow-right" /></button>
    </form>
  );
}

const own = label => [label, `/directory/diverse?group=${encodeURIComponent(label)}`];
const OWNERSHIP_CHIPS = [
  ['Women-owned', '/directory/women'],
  own('Black-owned'), own('Habesha-owned'), own('Latino-owned'),
  // behind "Show more":
  own('Asian-owned'), own('Native-owned'), own('Middle Eastern-owned'), own('Pacific Islander-owned'), own('Multiracial-owned'),
  // ['Online', '/directory/online'],   // Online coaching & training: hidden for now
];
const CHIPS_SHOWN = 4;


/** For states without a photo: an auto-drawn warm sunset scene with the state's own capital skyline and land shape. */
const SCENE = { sun: '#B8553F', gold: '#F4C27A' };   // same warm palette for every state, like the photo sunsets
function StateScene({ code }) {
  const s = STATES[code];
  if (!s) return null;
  return (
    <span className="city-scene" aria-hidden="true">
      <span className="city-sun" />
      <svg className="city-skyline" viewBox="0 0 1440 260" preserveAspectRatio="xMidYMax slice" dangerouslySetInnerHTML={{ __html: skyline(code, SCENE) }} />
      <svg className="city-ridge" viewBox="0 0 1440 110" preserveAspectRatio="none"><path fill="#2A1E2A" d={RIDGES[s.ridge] || RIDGES.mountains} /></svg>
    </span>
  );
}

export default function Home() {
  const p = usePlace();
  const where = placeName(p.state, p.city);
  useTitle(`Hello${where}`);
  const [counts, setCounts] = useState(null);
  const [favorites, setFavorites] = useState(null);
  const [latest, setLatest] = useState(null);
  const [deals, setDeals] = useState([]);
  const [showAllStates, setShowAllStates] = useState(false);
  const [showAllOwners, setShowAllOwners] = useState(false);

  useEffect(() => {
    setCounts(null); setFavorites(null); setLatest(null); setDeals([]);
    const where = { state: p.state, city: p.city };
    api('/api/businesses/category-counts', { query: where }).then(setCounts).catch(() => setCounts({}));
    api('/api/businesses', { query: { ...where, sort: 'rating', size: 8 } }).then(r => setFavorites(r.content)).catch(() => setFavorites([]));
    api('/api/businesses', { query: { ...where, sort: 'newest', size: 5 } }).then(r => setLatest(r.content)).catch(() => setLatest([]));
    api('/api/businesses', { query: { ...where, deals: true, size: 4 } }).then(r => setDeals(r.content)).catch(() => setDeals([]));
  }, [p.state, p.city]);

  const total = counts ? Object.values(counts).reduce((a, b) => a + b, 0) : null;
  const photo = photoUrl(p.state);
  const holiday = isHoliday();
  const topCats = counts ? Object.entries(counts).filter(([c, n]) => n > 0 && c !== 'Online coaching & courses').sort((a, b) => b[1] - a[1]).slice(0, 6) : [];

  return (
    <div className={`home-b${holiday ? ' holiday' : ''}`}>
      {holiday && <HolidayGarland />}
      <section className="container pt-4 position-relative">
        {holiday && <HolidayOrnaments />}
        <div className="greet">{greeting()}, {where}</div>
        <h1 className="home-title">Discover the owners who make {where} <span>feel like home</span></h1>
        <SearchBar />

        <Link to="/directory/all" className="city-card" style={photo ? { backgroundImage: `url(${photo})` } : undefined}>
          {!photo && <StateScene code={p.state} />}
          <span className="city-card-text">
            <span className="t">Explore {where}</span>
            <span className="s">{total == null ? 'Loading businesses…' : `${total} ${total === 1 ? 'business' : 'businesses'}`}</span>
          </span>
          <span className="city-card-go" aria-hidden="true"><i className="bi bi-map" /></span>
        </Link>

        <nav className="chip-scroll" aria-label="Browse">
          {topCats.map(([c]) => (
            <Link key={c} to={`/directory/all?category=${encodeURIComponent(c)}`} className="chip"><i className={`bi ${CATEGORY_ICONS[c] || 'bi-shop'}`} />{c}</Link>
          ))}
          {(showAllOwners ? OWNERSHIP_CHIPS : OWNERSHIP_CHIPS.slice(0, CHIPS_SHOWN)).map(([label, to]) => (
            <Link key={label} to={to} className="chip chip-soft">{label}<i className="bi bi-chevron-right" aria-hidden="true" /></Link>
          ))}
          <button type="button" className="chip chip-more" onClick={() => setShowAllOwners(v => !v)} aria-expanded={showAllOwners}>
            {showAllOwners ? 'Show less' : 'Show more'}<i className={`bi ${showAllOwners ? 'bi-chevron-up' : 'bi-chevron-down'}`} aria-hidden="true" />
          </button>
        </nav>
      </section>

      <section className="container pt-4">
        <div className="sec-head"><h2>Local favorites</h2><Link to="/directory/all?sort=rating">See all</Link></div>
        {!favorites ? <SkeletonRow /> : favorites.length === 0 ? (
          <div className="soft-box">We're just getting started in {where}. Know a great local business? <Link to="/list-your-business">Add it free</Link> or try <a href="#" onClick={e => { e.preventDefault(); p.setPlace('AZ', 'Phoenix'); }}>Phoenix, AZ</a>.</div>
        ) : (
          <div className="h-scroll">{favorites.map((b, i) => <div className="h-item" key={b.id}><BusinessCard b={b} index={i} /></div>)}</div>
        )}
      </section>

      {deals.length > 0 && (
        <section className="container pt-4">
          <div className="sec-head"><h2>Deals near you</h2><Link to="/directory/all?deals=1">All deals</Link></div>
          <div className="row g-4">{deals.map((b, i) => <div className="col-sm-6 col-xl-4" key={b.id}><BusinessCard b={b} index={i} /></div>)}</div>
        </section>
      )}

      {latest?.length > 0 && (
        <section className="container pt-4">
          <div className="sec-head"><h2>New on HelloBizUSA</h2><Link to="/directory/all?sort=newest">See all</Link></div>
          <div className="row g-4">{latest.map((b, i) => <div className="col-sm-6 col-xl-4" key={b.id}><BusinessCard b={b} index={i + 1} /></div>)}</div>
        </section>
      )}

      <section className="container pt-4">
        <div className="belongs">
          <div>
            <h2>Your business belongs here</h2>
            <p>Free listing in minutes. Add photos, hours and your story.</p>
          </div>
          <div className="d-flex gap-2 flex-wrap">
            <Link to="/list-your-business" className="btn btn-sun">List your business</Link>
            <Link to="/website-development" className="btn btn-outline-sun">Need a website?</Link>
          </div>
        </div>
      </section>

      <section className="container pt-5 pb-2">
        <div className="sec-head"><h2>Explore other states</h2></div>
        <div className="row g-3">
          {(showAllStates ? [...FEATURED, ...MORE_STATES] : FEATURED).map(code => (
            <div className="col-6 col-md-4 col-xl" key={code} style={{ minWidth: 200 }}>
              <button className={`state-photo ${p.state === code ? 'active' : ''}`} style={{ backgroundImage: `url(${photoUrl(code)})` }}
                onClick={() => { const c = p.citiesFor(code).find(x => x.listings > 0); p.setPlace(code, c ? c.name : ''); window.scrollTo({ top: 0, behavior: 'smooth' }); }}>
                {p.isLiveState(code) && <span className="live">Live</span>}
                <span className="info"><img className="flag" src={flagUrl(code)} alt="" /><span><span className="nm d-block">{STATES[code].name}</span><span className="nk">{STATES[code].nick}</span></span></span>
              </button>
            </div>
          ))}
        </div>
        <div className="text-center mt-3">
          <button type="button" className="btn btn-outline-sun rounded-pill px-4" onClick={() => setShowAllStates(v => !v)} aria-expanded={showAllStates}>
            {showAllStates ? 'Show fewer states' : 'Show more states'}
          </button>
        </div>
      </section>
    </div>
  );
}

function SkeletonRow() {
  return <div className="h-scroll" aria-busy="true" aria-label="Loading">{[0, 1, 2].map(i => <div key={i} className="h-item"><div className="lcard skeleton" /></div>)}</div>;
}
