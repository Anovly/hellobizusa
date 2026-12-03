import React, { useEffect, useState } from 'react';
import { api, errorText } from '../lib/api.js';

/** Stars + count. "No reviews, no stars": stars only appear once a business has enough ratings. */
export function StarRating({ rating, small }) {
  if (!rating) return null;
  const { count, average, showStars } = rating;
  if (!count) return null;                       // nothing shown until the first rating
  return (
    <span className={`rating ${small ? 'small' : ''}`} aria-label={showStars ? `${average} out of 5 from ${count} ratings` : `${count} ratings`}>
      {showStars && <><Stars value={average} /> <b className="ms-1">{average.toFixed(1)}</b></>}
      <span className="text-muted-2 ms-1">({count} {count === 1 ? 'rating' : 'ratings'})</span>
    </span>
  );
}

export function Stars({ value }) {
  return (
    <span className="stars" aria-hidden="true">
      {[1, 2, 3, 4, 5].map(i => {
        const fill = Math.max(0, Math.min(1, value - i + 1));     // 0..1 of this star
        return <span key={i} className="star" style={{ '--fill': `${Math.round(fill * 100)}%` }}>★</span>;
      })}
    </span>
  );
}

/** Tap 1-5 stars. One rating per device per business (you can change it). */
export function RateWidget({ businessId, onRated }) {
  const [summary, setSummary] = useState(null);
  const [hover, setHover] = useState(0);
  const [msg, setMsg] = useState('');
  useEffect(() => { api(`/api/reviews/${businessId}`).then(setSummary).catch(() => {}); }, [businessId]);
  const rate = async stars => {
    setMsg('');
    try {
      const s = await api(`/api/reviews/${businessId}`, { method: 'POST', body: { stars } });
      setSummary(s); setMsg('Thanks for rating!'); onRated?.(s);
    } catch (e) { setMsg(errorText(e)); }
  };
  const mine = summary?.myStars || 0;
  return (
    <div className="rate-widget">
      <div className="small fw-semibold mb-1">{mine ? 'Your rating' : 'Rate this business'}</div>
      <div className="d-flex gap-1" role="radiogroup" aria-label="Your rating" onMouseLeave={() => setHover(0)}>
        {[1, 2, 3, 4, 5].map(i => (
          <button key={i} type="button" role="radio" aria-checked={mine === i} aria-label={`${i} star${i > 1 ? 's' : ''}`}
            className="btn btn-link p-0 star-btn" onMouseEnter={() => setHover(i)} onClick={() => rate(i)}>
            <span aria-hidden="true">{(hover || mine) >= i ? '★' : '☆'}</span>
          </button>
        ))}
      </div>
      {summary && !summary.showStars && summary.count > 0 && (
        <div className="small text-muted-2 mt-1">Stars show once a business has {summary.minToShowStars} ratings.</div>
      )}
      {msg && <div className="small mt-1" role="status">{msg}</div>}
    </div>
  );
}
