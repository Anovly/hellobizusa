import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { OwnerTags, directionsUrl, isVerified } from './BusinessCard.jsx';
import { coverFor } from '../lib/covers.js';
import { StarRating } from './StarRating.jsx';
import { api, errorText } from '../lib/api.js';
import { Link } from '../lib/router.jsx';
import { safeUrl, telHref } from '../lib/format.js';
import { ReportProblem } from './ReportProblem.jsx';

/*
 * Compact "View details" popup (as in the original design). Cards call useBusinessModal().open(id).
 * The full page /business/:id stays for sharing and search engines ("Open full page").
 */
const Ctx = createContext({ open: () => {} });
export const useBusinessModal = () => useContext(Ctx);

const siteLabel = u => u.replace(/^https?:\/\/(www\.)?/, '').replace(/\/$/, '');
const typeLabel = b => (b.subtitle && b.subtitle.length <= 22 ? b.subtitle : b.category);

export function reviewLinks(b) {
  const where = b.online ? '' : ` ${b.address || `${b.city}, ${b.state}`}`;
  return {
    google: b.online
      ? `https://www.google.com/search?q=${encodeURIComponent(`${b.name} reviews`)}`
      : `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(b.name + where)}`,
    bbb: `https://www.bbb.org/search?find_country=USA&find_text=${encodeURIComponent(b.name)}`
      + (b.online ? '' : `&find_loc=${encodeURIComponent(`${b.city}, ${b.state}`)}`),
  };
}

/** Coupon "ticket": big discount on the left, details in the middle, code + Copy on the right. */
export function CouponTicket({ c }) {
  const [copied, setCopied] = useState(false);
  const v = c.discountValue == null ? null : Number(c.discountValue);
  const [big, small] = c.discountType === 'PERCENT' && v != null ? [`${v}%`, 'off']
    : c.discountType === 'AMOUNT' && v != null ? [`$${v}`, 'off']
    : c.discountType === 'FREE_ITEM' ? ['FREE', 'item'] : ['DEAL', ''];
  const until = c.endsOn ? new Date(c.endsOn + 'T00:00:00').toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' }) : null;
  const copy = async () => {
    try { await navigator.clipboard.writeText(c.code); setCopied(true); setTimeout(() => setCopied(false), 2000); } catch { /* clipboard blocked */ }
  };
  return (
    <div className="ticket">
      <div className="amt"><b>{big}</b>{small && <span>{small}</span>}</div>
      <div className="info">
        <div className="t">{c.title}</div>
        {c.details && <div>{c.details}</div>}
        <div className="text-muted-2 small mt-1">{until ? `Valid until ${until}` : 'No end date'} · show this screen{c.code ? ' or use the code' : ''}</div>
      </div>
      {c.code && (
        <div className="code"><span className="c">{c.code}</span>
          <button type="button" className="btn btn-sm btn-outline-sun py-0" onClick={copy}>{copied ? 'Copied!' : 'Copy code'}</button></div>
      )}
    </div>
  );
}

function RateInline({ businessId, onRated }) {
  const [mine, setMine] = useState(0);
  const [hover, setHover] = useState(0);
  const [msg, setMsg] = useState('');
  const [sum, setSum] = useState(null);
  useEffect(() => { api(`/api/reviews/${businessId}`).then(s => { setSum(s); setMine(s.myStars || 0); }).catch(() => {}); }, [businessId]);
  const rate = async stars => {
    setMsg('');
    try { const s = await api(`/api/reviews/${businessId}`, { method: 'POST', body: { stars } }); setSum(s); setMine(stars); setMsg('Thanks!'); onRated?.(s); }
    catch (e) { setMsg(errorText(e)); }
  };
  const n = sum?.count || 0;
  const label = `${n} rating${n === 1 ? '' : 's'}`;
  return (
    <div className="m-rate flex-wrap">
      <span>{mine ? 'Your rating:' : 'Rate:'}</span>
      <span role="radiogroup" aria-label="Your rating" onMouseLeave={() => setHover(0)}>
        {[1, 2, 3, 4, 5].map(i => (
          <button key={i} type="button" role="radio" aria-checked={mine === i} aria-label={`${i} star${i > 1 ? 's' : ''}`}
            className="m-star" onMouseEnter={() => setHover(i)} onClick={() => rate(i)}>{(hover || mine) >= i ? '★' : '☆'}</button>
        ))}
      </span>
      {msg && <span className="small text-muted-2" role="status">{msg}</span>}
      {sum && n > 0 && (
        <span className="m-rate-sum small text-muted-2 w-100">
          {sum.showStars && sum.average != null
            ? <><strong className="text-body">★ {sum.average.toFixed(1)}</strong> average from {label}</>
            : <>{label} so far · the average shows after {sum.minToShowStars}</>}
        </span>
      )}
    </div>
  );
}

/**
 * The business details card. Used in the popup window AND at the top of the full page
 * (/business/:id), so every place a business opens looks the same.
 */
export function BusinessDetails({ d, setD, cover: given, onClose, inPage = false, closeRef, titleId = 'm-title' }) {
  const b = d.card;
  const cover = given || coverFor(b);
  const site = safeUrl(b.website);
  const tags = (d.highlights?.length ? d.highlights : b.tags || []).slice(0, inPage ? 12 : 6);
  const unclaimed = b.verification !== 'OWNER_VERIFIED';
  const [copied, setCopied] = useState(false);
  const [reporting, setReporting] = useState(false);
  const share = async () => {
    const url = `${window.location.origin}/business/${b.id}`;
    try {
      if (navigator.share) await navigator.share({ title: b.name, url });
      else { await navigator.clipboard.writeText(url); setCopied(true); setTimeout(() => setCopied(false), 2000); }
    } catch { /* cancelled */ }
  };
  const claimLink = inPage
    ? <a className="claim" href="#claim" onClick={e => { e.preventDefault(); document.getElementById('claim')?.scrollIntoView({ behavior: 'smooth', block: 'center' }); }}>Own it? Claim it free</a>
    : <Link className="claim" to={`/business/${b.id}#claim`} onClick={onClose}>Own it? Claim it free</Link>;
  const Title = inPage ? 'h1' : 'h2';
  return (
    <>
      <div className="w-pic">
        {b.coverUrl ? <img className="photo" src={b.coverUrl} alt="" /> : <img src={cover.src} alt="" />}
        {onClose && <button ref={closeRef} className="w-x" aria-label="Close" onClick={onClose}><i className="bi bi-x-lg" /></button>}
      </div>
      <div className="w-body">
        <div className="lcard-type"><b>{typeLabel(b)}</b> · {b.online ? 'Online' : b.area || b.city}</div>
        <Title id={titleId} className="w-name">{b.name}{isVerified(b) && <i className="bi bi-patch-check-fill lcard-verified ms-2" role="img" aria-label="Verified" />}</Title>
        <div className="d-flex flex-wrap gap-2 align-items-center"><OwnerTags b={b} /><StarRating rating={b.rating} small /></div>
        {d.description && <p className="w-desc">{d.description}</p>}
        {d.ownerNote && <p className="small fst-italic mt-1 mb-0">“{d.ownerNote}”</p>}

        <div className="w-grid">
          <ul className="w-facts">
            <li><i className="bi bi-geo-alt" /><span>{b.online ? 'Online · anywhere in the USA' : b.address || `${b.city}, ${b.state}`}</span></li>
            {b.phone && <li><i className="bi bi-telephone" /><a href={telHref(b.phone)}>{b.phone}</a></li>}
            <li><i className="bi bi-globe2" />{site
              ? <a href={site} target="_blank" rel="noopener noreferrer">{siteLabel(site)}</a>
              : <span className="muted-i">Website coming soon</span>}</li>
            <li><i className="bi bi-clock" />{d.hours ? <span>{d.hours}</span> : <span className="muted-i">Hours not listed yet</span>}</li>
          </ul>
          <div className="w-good">
            <div className="t">Good to know</div>
            <ul>
              {d.sourceName
                ? <li>Listed from {safeUrl(d.sourceUrl) ? <a href={safeUrl(d.sourceUrl)} target="_blank" rel="noopener noreferrer">{d.sourceName}</a> : d.sourceName}</li>
                : b.verification === 'OWNER_VERIFIED' ? <li>Details confirmed by the owner</li>
                : b.verification === 'TEAM_CONFIRMED' ? <li>Details confirmed with the owner by our team</li> : <li>Listed from public sources</li>}
              {!d.hours && <li>Call ahead to confirm hours</li>}
            </ul>
            {unclaimed && claimLink}
          </div>
        </div>

        {tags.length > 0 && <div className="w-tags">{tags.map(t => <span key={t}>{t}</span>)}</div>}
        {(inPage ? d.coupons : d.coupons.slice(0, 2)).map(c => <CouponTicket key={c.id} c={c} />)}

        <div className="w-foot">
          {b.phone && <a className="w-btn" href={telHref(b.phone)}><i className="bi bi-telephone" />Call</a>}
          {!b.online && <a className={b.phone ? 'w-btn outline' : 'w-btn'} href={directionsUrl(b)} target="_blank" rel="noopener noreferrer"><i className="bi bi-sign-turn-right" />Directions</a>}
          {site && (b.online || inPage) && <a className="w-btn outline" href={site} target="_blank" rel="noopener noreferrer"><i className="bi bi-globe2" />Website</a>}
          {inPage
            ? <button type="button" className="w-btn outline" onClick={share}><i className="bi bi-share" />{copied ? 'Link copied' : 'Share'}</button>
            : <Link className="w-btn outline" to={`/business/${b.id}`} onClick={onClose}>Full page</Link>}
          <div className="ms-auto"><RateInline businessId={b.id} onRated={s => setD(x => ({ ...x, card: { ...x.card, rating: { ...x.card.rating, count: s.count, average: s.average, showStars: s.showStars } } }))} /></div>
        </div>
        <div className="w-more">
          See reviews on <a href={reviewLinks(b).google} target="_blank" rel="noopener noreferrer">Google ↗</a> · <a href={reviewLinks(b).bbb} target="_blank" rel="noopener noreferrer">BBB ↗</a> · <button type="button" className="link-btn" onClick={() => setReporting(true)}>Report a problem</button>
        </div>
      </div>
      {reporting && <ReportProblem b={b} onClose={() => setReporting(false)} />}
    </>
  );
}

function Modal({ id, cover: given, onClose }) {
  const [d, setD] = useState(null);
  const [error, setError] = useState(null);
  const closeBtn = useRef(null);

  useEffect(() => {
    setD(null); setError(null);
    api(`/api/businesses/${id}`).then(setD).catch(setError);
  }, [id]);
  useEffect(() => {
    const onKey = e => { if (e.key === 'Escape') onClose(); };
    document.addEventListener('keydown', onKey);
    const overflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    closeBtn.current?.focus();
    return () => { document.removeEventListener('keydown', onKey); document.body.style.overflow = overflow; };
  }, [onClose]);
  useEffect(() => { if (d) closeBtn.current?.focus(); }, [d]);

  const cover = given || (d?.card ? coverFor(d.card) : null);
  return (
    <div className="m-back" onMouseDown={e => e.target === e.currentTarget && onClose()}>
      <div className="w-card" role="dialog" aria-modal="true" aria-labelledby="m-title" style={cover ? { '--c': cover.color } : undefined}>
        {d ? <BusinessDetails d={d} setD={setD} cover={cover} onClose={onClose} closeRef={closeBtn} /> : (
          <>
            <div className="w-pic">{cover && <img src={cover.src} alt="" />}
              <button ref={closeBtn} className="w-x" aria-label="Close" onClick={onClose}><i className="bi bi-x-lg" /></button></div>
            <div className="w-body">
              {error ? <div className="alert alert-warning mb-0">{error.status === 404 ? 'This business is no longer listed.' : errorText(error)}</div>
                : <div className="text-muted-2 py-3" id="m-title">Loading…</div>}
            </div>
          </>
        )}
      </div>
    </div>
  );
}

export function BusinessModalProvider({ children }) {
  const [state, setState] = useState(null);       // { id, cover }
  const open = useCallback((bid, cover) => setState({ id: bid, cover }), []);
  const close = useCallback(() => setState(null), []);
  return (
    <Ctx.Provider value={{ open }}>
      {children}
      {state && <Modal id={state.id} cover={state.cover} onClose={close} />}
    </Ctx.Provider>
  );
}
