import React, { useEffect, useState } from 'react';
import Hero from '../components/Hero.jsx';
import GroupBanner from '../components/GroupBanner.jsx';
import { GROUP_BANNERS } from '../data/groupBanners.js';
import BusinessCard from '../components/BusinessCard.jsx';
import { Empty, ErrorBox, Pager, Spinner, pageTotal } from '../components/Common.jsx';
import { Link, navigate, useLocation } from '../lib/router.jsx';
import { usePlace } from '../lib/place.jsx';
import { api } from '../lib/api.js';
import { placeName } from '../data/states.js';
import { isHoliday } from '../lib/season.js';
import { HolidayCityDecor } from '../components/HolidayDecor.jsx';
import { useTitle } from '../lib/format.js';

const DIRS = {
  all: { title: 'Small businesses', icon: 'bi-shop', text: 'Independent, locally owned restaurants, shops and service pros.' },
  women: { title: 'Women-owned businesses', icon: 'bi-gender-female', text: 'Businesses at least 51% owned by women.' },
  diverse: { title: 'Diverse-Owned Businesses', icon: 'bi-people-fill', text: 'Black-, Habesha-, Latino-, Asian-, Native-owned and more.' },
  online: { title: 'Online coaching & training', icon: 'bi-laptop', text: 'Coaches, trainers and online courses. Join from anywhere in the USA.' },
};
const SHORT = { 'Habesha-owned': 'Habesha-owned (Ethiopian & Eritrean)' };

// Old links (/directory/minority?minority=X) still work: they move to /directory/diverse?group=X.
function useOldDiverseLink(params, query) {
  useEffect(() => {
    if (params.dir !== 'minority') return;
    const next = new URLSearchParams(query);
    if (next.get('minority')) { next.set('group', next.get('minority')); next.delete('minority'); }
    const s = next.toString();
    navigate(`/directory/diverse${s ? '?' + s : ''}`, { replace: true });
  }, [params.dir]);   // eslint-disable-line react-hooks/exhaustive-deps
}

export default function Directory({ params }) {
  const dir = DIRS[params.dir] ? params.dir : params.dir === 'minority' ? 'diverse' : 'all';
  const apiDir = dir === 'diverse' ? 'minority' : dir;   // the API still calls this list "minority"
  const meta = DIRS[dir];
  const p = usePlace();
  const { query } = useLocation();
  const category = query.get('category') || '';
  const minority = query.get('group') || query.get('minority') || '';   // the chosen group, e.g. Black-owned
  const topic = query.get('topic') || '';
  const q = query.get('q') || '';
  const sort = query.get('sort') || 'az';
  const deals = query.get('deals') === '1';
  const page = Number(query.get('page') || 0);
  const where = dir === 'online' ? 'the USA' : placeName(p.state, p.city);
  useTitle(`${meta.title} in ${where}`);
  useOldDiverseLink(params, query);

  const [catalog, setCatalog] = useState(null);
  const [counts, setCounts] = useState({});
  const [result, setResult] = useState(null);
  const [error, setError] = useState(null);
  const [text, setText] = useState(q);

  useEffect(() => { api('/api/businesses/catalog').then(setCatalog).catch(() => {}); }, []);
  useEffect(() => { setText(q); }, [q]);
  useEffect(() => {
    api('/api/businesses/category-counts', { query: { state: p.state, city: p.city, dir: apiDir } }).then(setCounts).catch(() => setCounts({}));
  }, [p.state, p.city, apiDir]);
  const load = () => {
    setResult(null); setError(null);
    api('/api/businesses', { query: { state: p.state, city: p.city, dir: apiDir, category, minority, topic, q, sort, page, size: 24, deals: deals || undefined } })
      .then(setResult).catch(setError);
  };
  useEffect(load, [p.state, p.city, dir, category, minority, topic, q, sort, page, deals]);   // eslint-disable-line react-hooks/exhaustive-deps

  const go = changes => {
    const next = new URLSearchParams(query);
    Object.entries({ page: '', ...changes }).forEach(([k, v]) => v ? next.set(k, v) : next.delete(k));
    const s = next.toString();
    navigate(`/directory/${dir}${s ? '?' + s : ''}`);
  };

  const chips = dir === 'online' ? catalog?.onlineTopics : null;   // groups are in the Diverse-owned dropdown
  const chipKey = 'topic';
  const [ddOpen, setDdOpen] = useState(false);
  useEffect(() => { setDdOpen(false); }, [dir, minority]);
  const chipValue = dir === 'diverse' ? minority : topic;

  const holiday = isHoliday();
  const banner = dir === 'diverse' ? GROUP_BANNERS[minority] : null;   // picture header for some groups
  const searchBox = (
    <>
      <form className="search-card one-line mb-3" role="search" onSubmit={e => { e.preventDefault(); go({ q: text }); }}>
        <div className="row g-0">
          <div className="q"><div className="input-group"><span className="input-group-text border-0"><i className="bi bi-search" /></span>
            <input className="form-control" type="search" placeholder="Name, food, service…" aria-label="Search in this directory" value={text} onChange={e => setText(e.target.value)} /></div></div>
          <div className="divider hide-sm">
            <select className="form-select" aria-label="Category" value={category} onChange={e => go({ category: e.target.value })}>
              <option value="">All categories</option>
              {(catalog?.categories || []).map(c => <option key={c} value={c}>{c}{counts[c] ? ` (${counts[c]})` : ''}</option>)}
            </select>
          </div>
          <div className="go"><button className="btn btn-sun">Search</button></div>
        </div>
      </form>
      {chips && (
        <div className="chip-row" aria-label="Filter">
          <button className={!chipValue ? 'on' : ''} aria-pressed={!chipValue} onClick={() => go({ [chipKey]: '' })}>All</button>
          {chips.map(c => <button key={c} className={chipValue === c ? 'on' : ''} aria-pressed={chipValue === c} onClick={() => go({ [chipKey]: c })}>{SHORT[c] || c}</button>)}
        </div>
      )}
    </>
  );
  return (
    <>
      {banner ? (
        <GroupBanner banner={banner} where={where}>
          {searchBox}
        </GroupBanner>
      ) : (
        <Hero compact plain light={holiday} decor={holiday ? <HolidayCityDecor /> : null} eyebrow={meta.title} title={<>{meta.title} in {where}</>}>
          <p className="lead mb-4">{meta.text}</p>
          {searchBox}
        </Hero>
      )}
      <div className="container py-4">
        <nav className="d-flex flex-wrap gap-2 mb-3" aria-label="Directories">
          {Object.entries(DIRS).filter(([k]) => k !== 'online' || dir === 'online').map(([k, d]) => k === 'diverse' ? (   /* Online coaching hidden from the menu for now */
            <div key={k} className={`dir-dd ${ddOpen ? 'open' : ''}`} onMouseLeave={() => setDdOpen(false)}>
              <Link to={`/directory/${k}`} className={`cat-chip text-decoration-none ${k === dir ? 'active' : ''}`} aria-haspopup="true">
                <i className={`bi ${d.icon} me-1`} />{dir === 'diverse' && minority ? (SHORT[minority] || minority) : d.title.replace(/ businesses$/i, '')}
              </Link>
              <button type="button" className={`cat-chip dir-dd-toggle ${k === dir ? 'active' : ''}`} aria-label="Choose a diverse-owned group" aria-expanded={ddOpen} onClick={() => setDdOpen(v => !v)}>
                <i className="bi bi-chevron-down" aria-hidden="true" />
              </button>
              <div className="dir-dd-menu" role="menu">
                <Link role="menuitem" to="/directory/diverse" className={dir === 'diverse' && !minority ? 'on' : ''}>All diverse-owned</Link>
                {(catalog?.minorityLabels || []).map(m => (
                  <Link role="menuitem" key={m} to={`/directory/diverse?group=${encodeURIComponent(m)}`} className={dir === 'diverse' && minority === m ? 'on' : ''}>{SHORT[m] || m}</Link>
                ))}
              </div>
            </div>
          ) : (
            <Link key={k} to={`/directory/${k}`} className={`cat-chip text-decoration-none ${k === dir ? 'active' : ''}`}><i className={`bi ${d.icon} me-1`} />{d.title.replace(/ businesses$/i, '')}</Link>
          ))}
          <button className={`cat-chip ${deals ? 'active' : ''}`} aria-pressed={deals} onClick={() => go({ deals: deals ? '' : '1' })}>
            <i className="bi bi-tag-fill me-1" />Deals</button>
          <select className="form-select form-select-sm ms-auto" style={{ width: 'auto' }} aria-label="Sort" value={sort} onChange={e => go({ sort: e.target.value })}>
            <option value="az">Name A–Z</option><option value="rating">Most rated</option><option value="newest">Newest</option>
          </select>
        </nav>

        <ErrorBox error={error} onRetry={load} />
        {!result && !error && <Spinner />}
        {result && (
          <>
            <div className="small text-muted-2 mb-3" role="status">{pageTotal(result)} {pageTotal(result) === 1 ? 'business' : 'businesses'} found{q && <> for "<b>{q}</b>"</>}{deals && ' with a current deal'}</div>
            {result.content.length === 0 ? (
              <Empty title="No businesses here yet" icon="bi-shop">
                Try another category or city, or <Link to="/list-your-business">add a business you love</Link>.
              </Empty>
            ) : (
              <div className="row g-4">
                {result.content.map((b, i) => <div className="col-sm-6 col-lg-4 col-xxl-3" key={b.id}><BusinessCard b={b} index={i} /></div>)}
              </div>
            )}
            <Pager page={result} onPage={n => go({ page: n ? String(n) : '' })} />
          </>
        )}
      </div>
    </>
  );
}
