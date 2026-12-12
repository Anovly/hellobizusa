import React, { useEffect, useState } from 'react';
import { directionsUrl } from '../components/BusinessCard.jsx';
import { BusinessDetails } from '../components/BusinessModal.jsx';
import { coverFor } from '../lib/covers.js';
import { ErrorBox, Spinner, useLoad } from '../components/Common.jsx';
import { Link, navigate } from '../lib/router.jsx';
import { api, errorText } from '../lib/api.js';
import { useAuth } from '../lib/auth.jsx';
import { useStepUp } from '../lib/stepup.jsx';
import { telHref, useTitle } from '../lib/format.js';

function ClaimBox({ business }) {
  const { user } = useAuth();
  const { verified } = useStepUp();
  const [open, setOpen] = useState(false);
  const [message, setMessage] = useState('');
  const [state, setState] = useState({ busy: false, done: false, error: '' });
  if (business.card.verification === 'OWNER_VERIFIED') return null;   // already claimed
  const submit = async e => {
    e.preventDefault();
    setState({ busy: true, done: false, error: '' });
    try {
      await verified(() => api(`/api/owner/businesses/claim/${business.card.id}`, { method: 'POST', body: { message } }));
      setState({ busy: false, done: true, error: '' });
    } catch (err) { setState({ busy: false, done: false, error: err.cancelled ? '' : errorText(err) }); }
  };
  return (
    <div className="info-block mt-3" id="claim">
      <div className="fw-bold"><i className="bi bi-person-check me-1 text-sun" />Is this your business?</div>
      <p className="small text-muted-2 mb-2">Claim it to add photos, a short video, coupons and your website. Our team confirms with you by phone or email.</p>
      {state.done ? <div className="alert alert-success small mb-0">Thanks! Your claim was sent. You can follow it in <Link to="/portal">your portal</Link>.</div>
        : !user ? (
          <div className="d-flex flex-wrap align-items-center gap-2">
            <button className="btn btn-sm btn-sun" onClick={() => navigate(`/register?claim=${business.card.id}`)}>Claim this business</button>
            <span className="small">Have an account? <Link to={`/login?next=${encodeURIComponent(`/business/${business.card.id}#claim`)}`}>Sign in</Link></span>
          </div>
        )
        : !open ? <button className="btn btn-sm btn-sun" onClick={() => setOpen(true)}>Claim this business</button>
        : (
          <form onSubmit={submit}>
            <textarea className="form-control form-control-sm mb-2" rows={3} maxLength={1000} placeholder="Your role (owner, manager…) and the best time to call you"
              value={message} onChange={e => setMessage(e.target.value)} aria-label="Message to our team" />
            <button className="btn btn-sm btn-sun" disabled={state.busy}>{state.busy ? 'Sending…' : 'Send claim'}</button>
          </form>
        )}
      {state.error && <div className="alert alert-danger small mt-2 mb-0">{state.error}</div>}
    </div>
  );
}

export default function BusinessPage({ params }) {
  const { data: d, error, loading, reload, setData } = useLoad(() => api(`/api/businesses/${params.id}`), [params.id]);
  useTitle(d?.card?.name);
  useEffect(() => {                                  // "Claim it free" links land on the claim box
    if (d && window.location.hash === '#claim') setTimeout(() => document.getElementById('claim')?.scrollIntoView({ behavior: 'smooth', block: 'center' }), 50);
  }, [d]);
  if (loading) return <div className="container py-5"><Spinner /></div>;
  if (error) return <div className="container py-5"><ErrorBox error={error.status === 404 ? 'This business is not listed (or is no longer listed).' : error} onRetry={error.status === 404 ? null : reload} /><Link to="/directory/all">Back to the directory</Link></div>;
  const b = d.card;
  const cover = coverFor(b);
  const images = d.media.filter(m => m.kind === 'IMAGE');
  const videos = d.media.filter(m => m.kind === 'VIDEO');

  return (
    <div className="container py-4 page-has-sticky business-page">
      <nav aria-label="breadcrumb" className="small mb-2">
        <ol className="breadcrumb mb-0">
          <li className="breadcrumb-item"><Link to="/directory/all">Directory</Link></li>
          <li className="breadcrumb-item"><Link to={`/directory/all?category=${encodeURIComponent(b.category)}`}>{b.category}</Link></li>
          <li className="breadcrumb-item active" aria-current="page">{b.name}</li>
        </ol>
      </nav>
      {/* Same card as the "View details" window, so every business opens the same way */}
      <article className="w-card in-page" style={{ '--c': cover.color }} aria-labelledby="b-title">
        <BusinessDetails d={d} setD={u => setData(typeof u === 'function' ? u(d) : u)} cover={cover} inPage titleId="b-title" />
      </article>

      {(videos.length > 0 || images.length > 1) && (
        <section className="w-card in-page mt-3"><div className="w-body">
          {videos.length > 0 && <><h2 className="h5 fw-bold">Video</h2>
            {videos.map(v => <video key={v.id} className="w-100 rounded-4 mb-3" src={v.url} controls muted playsInline preload="metadata" aria-label={v.caption || `${b.name} video`} />)}</>}
          {images.length > 1 && <><h2 className="h5 fw-bold">Photos</h2>
            <div className="row g-2">{images.map(m => <div className="col-6 col-md-4" key={m.id}><img className="gallery-img" src={m.url} alt={m.caption || b.name} loading="lazy" /></div>)}</div></>}
        </div></section>
      )}

      <div className="in-page-narrow"><ClaimBox business={d} /></div>

      {(b.phone || !b.online) && (
        <div className="sticky-actions d-lg-none">
          {b.phone && <a className="btn btn-sun" href={telHref(b.phone)}><i className="bi bi-telephone me-2" />Call now</a>}
          {!b.online && <a className="btn btn-soft" href={directionsUrl(b)} target="_blank" rel="noopener noreferrer"><i className="bi bi-sign-turn-right me-2" />Directions</a>}
        </div>
      )}
    </div>
  );
}
