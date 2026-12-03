import React from 'react';
import { Link } from '../lib/router.jsx';
import { artFor } from '../lib/coverArt.js';
import { StarRating } from './StarRating.jsx';
import { safeUrl, telHref } from '../lib/format.js';
import { useBusinessModal } from './BusinessModal.jsx';
import { coverFor } from '../lib/covers.js';

const GRADS = ['c1', 'c2', 'c3', 'c4', 'c5', 'c6'];
/** Google Maps directions to the business (opens the Maps app on phones). */
export const directionsUrl = b => `https://www.google.com/maps/dir/?api=1&destination=${encodeURIComponent(`${b.name} ${b.address || `${b.city}, ${b.state}`}`)}`;

export const gradFor = b => GRADS[[...(b.category || '')].reduce((a, c) => a + c.charCodeAt(0), 0) % GRADS.length];

export function OwnershipTags({ b, withVerification = false }) {
  const local = !b.womenOwned && !b.minorityOwned && !b.online;
  return (
    <div className="d-flex flex-wrap gap-1">
      {b.womenOwned && <span className="own own-w"><i className="bi bi-gender-female" />Woman-owned</span>}
      {b.minorityOwned && <span className={`own ${b.minorityOwned.startsWith('Latin') ? 'own-l' : 'own-m'}`}><i className="bi bi-people-fill" />{b.minorityOwned}</span>}
      {b.online && <span className="own own-o"><i className="bi bi-laptop" />Online{b.topic ? ` · ${b.topic}` : ''}</span>}
      {local && <span className="own own-local"><i className="bi bi-shop" />Locally owned</span>}
      {withVerification && <VerificationBadge v={b.verification} />}
    </div>
  );
}

/** Confirmed by our team / Owner verified. Unverified listings show no badge. */
export function VerificationBadge({ v }) {
  if (v === 'OWNER_VERIFIED') return <span className="own own-v" title="The owner claimed or registered this listing"><i className="bi bi-patch-check-fill" />Owner verified</span>;
  if (v === 'TEAM_CONFIRMED') return <span className="own own-t" title="Our team confirmed these details with the owner"><i className="bi bi-telephone-check" />Confirmed by our team</span>;
  return null;   // unverified: show nothing on cards (the business page explains where the details came from)
}

const shortDate = d => d ? new Date(d + 'T00:00:00').toLocaleDateString(undefined, { month: 'short', day: 'numeric' }) : '';

/** Cover: the owner's photo if uploaded, otherwise a drawing for the type of business. */
export function Cover({ b, className = 'cover', children }) {
  return (
    <div className={`${className} ${gradFor(b)}`}>
      {b.coverUrl
        ? <img className="cover-img" src={b.coverUrl} alt={`${b.name}`} loading="lazy" />
        : <span className="cover-art" aria-hidden="true" dangerouslySetInnerHTML={{ __html: artFor(b) }} />}
      {children}
    </div>
  );
}

const typeLabel = b => (b.subtitle && b.subtitle.length <= 22 ? b.subtitle : b.category);
const siteLabel = u => u.replace(/^https?:\/\/(www\.)?/, '').replace(/\/$/, '');

export const isVerified = b => b.verification === 'OWNER_VERIFIED' || b.verification === 'TEAM_CONFIRMED';
const whereLabel = b => (b.online ? 'Online' : b.area || b.city);

/** Black-outlined ownership tag (one per kind). */
export function OwnerTags({ b }) {
  const tags = [];
  if (b.minorityOwned) tags.push(b.minorityOwned);
  if (b.womenOwned) tags.push('Woman-owned');
  if (!tags.length) return null;
  return (
    <div className="own-row">
      {tags.map(t => <span key={t} className="own-outline"><i className={`bi ${t === 'Woman-owned' ? 'bi-gender-female' : 'bi-people'}`} aria-hidden="true" />{t}</span>)}
    </div>
  );
}

/**
 * Listing card: category picture, type · area, name, ownership, short description, address,
 * "View details" + directions in the picture's colour, and a claim line for unclaimed listings.
 * Phone, website, hours and tags are in the details window.
 */
export default function BusinessCard({ b, index }) {
  const cover = coverFor(b, index);
  const { open } = useBusinessModal();
  const show = e => { if (e.metaKey || e.ctrlKey || e.shiftKey) return; e.preventDefault(); open(b.id, cover); };
  return (
    <div className="lcard" style={{ '--c': cover.color }}>
      <Link to={`/business/${b.id}`} className="lcard-pic" tabIndex={-1} aria-hidden="true" onClick={show}>
        {b.coverUrl
          ? <img className="photo" src={b.coverUrl} alt="" loading="lazy" />
          : <img src={cover.src} alt="" loading="lazy" />}
        {b.deal && <span className="deal-ribbon">{b.deal.label}</span>}
      </Link>
      <div className="lcard-body">
        <div className="lcard-type"><b>{typeLabel(b)}</b> · {whereLabel(b)}</div>
        <h3 className="lcard-name">
          <Link to={`/business/${b.id}`} onClick={show}>{b.name}</Link>
          {isVerified(b) && <i className="bi bi-patch-check-fill lcard-verified" role="img" aria-label="Verified" title="Verified" />}
        </h3>
        <OwnerTags b={b} />
        {b.deal && <div className="biz-deal"><i className="bi bi-tag-fill" />{b.deal.title}{b.deal.endsOn && <> · ends {shortDate(b.deal.endsOn)}</>}</div>}
        {b.blurb && <p className="lcard-desc">{b.blurb}</p>}
        <div className="lcard-addr"><i className="bi bi-geo-alt" aria-hidden="true" />{b.online ? 'Online · anywhere in the USA' : b.address || `${b.city}, ${b.state}`}</div>
        <div className="lcard-space" />
        <div className="lcard-actions">
          <Link to={`/business/${b.id}`} className="lcard-btn" onClick={show}>View details</Link>
          {!b.online && (b.address || b.city) && (
            <a className="lcard-dir" href={directionsUrl(b)} target="_blank" rel="noopener noreferrer" aria-label={`Directions to ${b.name}`} title="Get directions">
              <i className="bi bi-sign-turn-right" /></a>
          )}
        </div>
        {b.verification !== 'OWNER_VERIFIED' && (
          <div className="lcard-claim">Is this your business? <Link to={`/business/${b.id}#claim`}>Claim it free</Link></div>
        )}
      </div>
    </div>
  );
}
