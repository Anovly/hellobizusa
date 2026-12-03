import React, { useEffect, useState } from 'react';
import BusinessFields, { EMPTY_BUSINESS, formFromManage, formToApi } from '../../components/BusinessFields.jsx';
import { ErrorBox, Field, Spinner } from '../../components/Common.jsx';
import { StatusBadge } from '../../components/RequestThread.jsx';
import { api, errorText } from '../../lib/api.js';
import { useStepUp } from '../../lib/stepup.jsx';
import { Link, navigate } from '../../lib/router.jsx';
import { fmtDate, safeUrl } from '../../lib/format.js';

/** Reads a video's length in the browser so we can tell the owner before uploading (the server checks too). */
const videoSeconds = file => new Promise(resolve => {
  const v = document.createElement('video');
  v.preload = 'metadata';
  v.onloadedmetadata = () => { URL.revokeObjectURL(v.src); resolve(Math.round(v.duration)); };
  v.onerror = () => resolve(null);
  v.src = URL.createObjectURL(file);
});

function DraftFromWebsite({ onDraft }) {
  const [url, setUrl] = useState('');
  const [state, setState] = useState({ busy: false, error: '' });
  const run = async e => {
    e.preventDefault(); setState({ busy: true, error: '' });
    try { onDraft(await api('/api/owner/listing-draft', { method: 'POST', body: { url: /^https?:\/\//.test(url) ? url : 'https://' + url } })); setState({ busy: false, error: '' }); }
    catch (err) { setState({ busy: false, error: errorText(err) }); }
  };
  return (
    <form className="draft-box mb-4" onSubmit={run}>
      <div className="fw-semibold mb-1"><i className="bi bi-stars text-sun me-1" />AI Listing Builder</div>
      <div className="small text-muted-2 mb-2">Have a website or menu page? Paste it and our AI fills in the form for you. Please check everything before saving.</div>
      <div className="input-group">
        <input className="form-control" placeholder="yourbusiness.com" value={url} onChange={e => setUrl(e.target.value)} aria-label="Your website address" required />
        <button className="btn btn-sun" disabled={state.busy}>{state.busy ? 'Reading…' : 'Fill the form'}</button>
      </div>
      {state.error && <div className="small text-danger mt-1">{state.error}</div>}
    </form>
  );
}

function Media({ m, limits, onChange }) {
  const { verified } = useStepUp();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [caption, setCaption] = useState('');
  const id = m.detail.card.id;
  const images = m.detail.media.filter(x => x.kind === 'IMAGE');
  const videos = m.detail.media.filter(x => x.kind === 'VIDEO');
  const upload = async file => {
    setError('');
    const isVideo = file.type.startsWith('video/');
    let seconds = null;
    if (isVideo) {
      seconds = await videoSeconds(file);
      if (limits && seconds && seconds > limits.maxVideoSeconds) { setError(`Videos can be up to ${limits.maxVideoSeconds} seconds on your plan (this one is ${seconds}s).`); return; }
    }
    const form = new FormData();
    form.append('file', file);
    if (caption) form.append('caption', caption);
    if (seconds) form.append('durationSeconds', String(seconds));
    setBusy(true);
    try { onChange(await verified(() => api(`/api/owner/businesses/${id}/media`, { method: 'POST', form }))); setCaption(''); }
    catch (e) { if (!e.cancelled) setError(errorText(e)); }
    finally { setBusy(false); }
  };
  const act = async (fn) => { setError(''); try { onChange(await fn()); } catch (e) { setError(errorText(e)); } };
  return (
    <div>
      {limits && <p className="small text-muted-2">Your plan: up to <b>{limits.photos}</b> photos, <b>{limits.videos}</b> video{limits.videos === 1 ? '' : 's'}{limits.videos > 0 && <> of {limits.maxVideoSeconds} seconds</>}. <Link to="/portal/plan">Need more?</Link></p>}
      <div className="row g-3 mb-3">
        {images.map((x, i) => (
          <div className="col-6 col-md-4 col-xl-3" key={x.id}>
            <div className="media-tile">
              <img src={x.url} alt={x.caption || ''} />
              {i === 0 && <span className="badge text-bg-dark position-absolute top-0 start-0 m-2">Cover</span>}
              <div className="d-flex gap-1 p-2">
                {i > 0 && <button className="btn btn-sm btn-light" onClick={() => act(() => api(`/api/owner/businesses/${id}/media/${x.id}/cover`, { method: 'POST' }))}>Make cover</button>}
                <button className="btn btn-sm btn-outline-danger ms-auto" aria-label="Delete photo" onClick={() => act(() => api(`/api/owner/businesses/${id}/media/${x.id}`, { method: 'DELETE' }))}><i className="bi bi-trash" /></button>
              </div>
            </div>
          </div>
        ))}
        {videos.map(x => (
          <div className="col-md-6" key={x.id}>
            <div className="media-tile">
              <video src={x.url} controls muted playsInline preload="metadata" />
              <div className="d-flex p-2 small align-items-center">{x.durationSeconds ? `${x.durationSeconds}s video` : 'Video'}
                <button className="btn btn-sm btn-outline-danger ms-auto" aria-label="Delete video" onClick={() => act(() => api(`/api/owner/businesses/${id}/media/${x.id}`, { method: 'DELETE' }))}><i className="bi bi-trash" /></button></div>
            </div>
          </div>
        ))}
      </div>
      <div className="row g-2 align-items-end">
        <div className="col-md-6"><label className="form-label small fw-semibold" htmlFor="cap">Caption (optional)</label>
          <input id="cap" className="form-control" maxLength={140} value={caption} onChange={e => setCaption(e.target.value)} /></div>
        <div className="col-md-6">
          <label className={`btn btn-sun w-100 mb-0 ${busy ? 'disabled' : ''}`}>
            <i className="bi bi-cloud-arrow-up me-1" />{busy ? 'Uploading…' : 'Upload photo or short video'}
            <input type="file" hidden accept="image/jpeg,image/png,image/webp,video/mp4,video/webm,video/quicktime" disabled={busy}
              onChange={e => { const f = e.target.files[0]; e.target.value = ''; if (f) upload(f); }} />
          </label>
        </div>
      </div>
      <div className="form-text">JPG, PNG or WebP photos up to 8 MB. MP4/WebM/MOV videos up to 25 MB. Only upload photos you took or have permission to use.</div>
      {error && <div className="alert alert-danger small mt-2">{error}</div>}
    </div>
  );
}

const EMPTY_COUPON = { title: '', details: '', code: '', discountType: 'PERCENT', discountValue: '10', startsOn: '', endsOn: '', active: true };

function Coupons({ m, limits, onChange }) {
  const { verified } = useStepUp();
  const [form, setForm] = useState(EMPTY_COUPON);
  const [state, setState] = useState({ busy: false, error: null });
  const id = m.detail.card.id;
  const coupons = m.detail.coupons;
  const payload = f => ({ ...f, discountValue: f.discountValue === '' ? null : Number(f.discountValue), startsOn: f.startsOn || null, endsOn: f.endsOn || null });
  const add = async e => {
    e.preventDefault(); setState({ busy: true, error: null });
    try { onChange(await verified(() => api(`/api/owner/businesses/${id}/coupons`, { method: 'POST', body: payload(form) }))); setForm(EMPTY_COUPON); setState({ busy: false, error: null }); }
    catch (err) { setState({ busy: false, error: err.cancelled ? null : err }); }
  };
  const toggle = async c => {
    try {
      onChange(await verified(() => api(`/api/owner/businesses/${id}/coupons/${c.id}`, { method: 'PUT',
        body: { title: c.title, details: c.details, code: c.code, discountType: c.discountType, discountValue: c.discountValue, startsOn: c.startsOn, endsOn: c.endsOn, active: !c.active } })));
    } catch (err) { if (!err.cancelled) setState({ busy: false, error: err }); }
  };
  const remove = async c => { try { onChange(await api(`/api/owner/businesses/${id}/coupons/${c.id}`, { method: 'DELETE' })); } catch (err) { setState({ busy: false, error: err }); } };
  const full = limits && coupons.length >= limits.coupons;
  return (
    <div>
      {limits && <p className="small text-muted-2">Your plan allows <b>{limits.coupons}</b> coupon{limits.coupons === 1 ? '' : 's'}. {limits.coupons === 0 && <Link to="/portal/plan">Upgrade to add coupons.</Link>}</p>}
      {coupons.map(c => (
        <div key={c.id} className="biz-row">
          <div className="flex-grow-1"><div className="fw-semibold">{c.title} {c.code && <span className="font-monospace small">({c.code})</span>}</div>
            <div className="small text-muted-2">{c.details} {c.endsOn && `· ends ${fmtDate(c.endsOn)}`}</div></div>
          <span className={`badge ${c.live ? 'text-bg-success' : 'text-bg-light'}`}>{c.live ? 'Showing' : c.active ? 'Scheduled / ended' : 'Paused'}</span>
          <button className="btn btn-sm btn-light" onClick={() => toggle(c)}>{c.active ? 'Pause' : 'Resume'}</button>
          <button className="btn btn-sm btn-outline-danger" aria-label="Delete coupon" onClick={() => remove(c)}><i className="bi bi-trash" /></button>
        </div>
      ))}
      {!full && (
        <form className="row g-3 mt-2" onSubmit={add}>
          <Field label="Coupon title" name="title" required maxLength={100} placeholder="10% off your first visit" form={form} setForm={setForm} errors={state.error?.fieldErrors} col="col-md-6" />
          <Field label="Code (optional)" name="code" maxLength={30} placeholder="HELLO10" form={form} setForm={setForm} col="col-md-3" />
          <Field label="Type" name="discountType" as="select" options={[{ value: 'PERCENT', label: 'Percent off' }, { value: 'AMOUNT', label: 'Dollars off' }, { value: 'FREE_ITEM', label: 'Free item' }, { value: 'OTHER', label: 'Other' }]} form={form} setForm={setForm} col="col-md-3" />
          {['PERCENT', 'AMOUNT'].includes(form.discountType) && <Field label={form.discountType === 'PERCENT' ? 'Percent' : 'Dollars'} name="discountValue" type="number" min="0" max={form.discountType === 'PERCENT' ? 100 : 100000} form={form} setForm={setForm} col="col-md-3" />}
          <Field label="Starts" name="startsOn" type="date" form={form} setForm={setForm} col="col-md-3" />
          <Field label="Ends" name="endsOn" type="date" form={form} setForm={setForm} col="col-md-3" />
          <Field label="Details / conditions" name="details" maxLength={500} placeholder="Dine-in only. One per customer." form={form} setForm={setForm} col="col-md-12" />
          <div className="col-12"><button className="btn btn-sun" disabled={state.busy || limits?.coupons === 0}>{state.busy ? 'Saving…' : 'Add coupon'}</button></div>
        </form>
      )}
      <ErrorBox error={state.error} />
    </div>
  );
}

function WebsiteHelp({ m }) {
  const site = safeUrl(m.detail.card.website);
  return (
    <div>
      <p>{site ? <>Your listing links to <a href={site} target="_blank" rel="noopener noreferrer">{site}</a>. Change it under <b>Details</b>.</> : <>Your listing shows <b>"Website coming soon"</b>. Add your address under <b>Details</b> when you have one.</>}</p>
      <div className="row g-3">
        <div className="col-md-6"><div className="next-card idea">
          <div className="fw-bold">{site ? 'Improve my website' : 'Build me a website'}</div>
          <div className="small">Landing page from $997 · up to 5 pages $1,497 · 6-10 pages $2,997. Our AI business analyst collects your menu, photos and goals.</div>
          <Link to="/website-development" className="btn btn-sm btn-sun align-self-start mt-1">Start my website request</Link>
        </div></div>
      </div>
    </div>
  );
}

export default function BusinessEditor({ id }) {
  const { verified } = useStepUp();
  const [catalog, setCatalog] = useState(null);
  const [limits, setLimits] = useState(null);
  const [m, setM] = useState(null);
  const [form, setForm] = useState(EMPTY_BUSINESS);
  const [tab, setTab] = useState('details');
  const [state, setState] = useState({ loading: !!id, busy: false, error: null, saved: '' });

  useEffect(() => {
    api('/api/businesses/catalog').then(setCatalog).catch(() => {});
    api('/api/owner/businesses/limits').then(setLimits).catch(() => {});
  }, []);
  useEffect(() => {
    if (!id) return;
    api(`/api/owner/businesses/${id}`).then(x => { setM(x); setForm(formFromManage(x)); setState(s => ({ ...s, loading: false })); })
      .catch(error => setState(s => ({ ...s, loading: false, error })));
  }, [id]);

  const save = async e => {
    e?.preventDefault();
    setState(s => ({ ...s, busy: true, error: null, saved: '' }));
    try {
      const body = formToApi(form);
      const saved = id ? await verified(() => api(`/api/owner/businesses/${id}`, { method: 'PUT', body }))
                       : await api('/api/owner/businesses', { method: 'POST', body });
      setM(saved); setForm(formFromManage(saved));
      setState(s => ({ ...s, busy: false, saved: 'Saved' }));
      if (!id) navigate(`/portal/businesses/${saved.detail.card.id}`, { replace: true });
    } catch (err) { setState(s => ({ ...s, busy: false, error: err.cancelled ? null : err })); }
  };
  const submit = async () => {
    setState(s => ({ ...s, busy: true, error: null, saved: '' }));
    try { const x = await verified(() => api(`/api/owner/businesses/${id}/submit`, { method: 'POST' })); setM(x); setState(s => ({ ...s, busy: false, saved: 'Sent for review. You will find the request number under Requests.' })); }
    catch (err) { setState(s => ({ ...s, busy: false, error: err.cancelled ? null : err })); }
  };
  const fill = d => setForm(f => ({ ...f, ...Object.fromEntries(Object.entries({
    name: d.name, category: catalog?.categories.includes(d.category) ? d.category : f.category, subtitle: d.subtitle, description: d.description,
    address: d.address, city: d.city, state: d.state && d.state.length === 2 ? d.state.toUpperCase() : f.state, phone: d.phone, hours: d.hours,
    tags: d.tags?.join(', '), highlights: d.highlights?.join(', '),
  }).filter(([, v]) => v)) }));

  if (state.loading) return <Spinner />;
  if (id && !m) return <ErrorBox error={state.error || 'Business not found.'} />;
  const canSubmit = m && ['DRAFT', 'REJECTED'].includes(m.status);

  return (
    <div className="info-block">
      <div className="d-flex flex-wrap align-items-center gap-2 mb-3">
        <Link to="/portal" className="small">← Overview</Link>
        <h2 className="h5 fw-bold mb-0 ms-2 flex-grow-1">{m ? m.detail.card.name : 'Add your business'}</h2>
        {m && <StatusBadge status={m.status} />}
        {m?.status === 'PUBLISHED' && <Link className="btn btn-sm btn-light" to={`/business/${m.detail.card.id}`}>View listing</Link>}
      </div>
      {m?.reviewNote && ['REJECTED', 'SUSPENDED'].includes(m.status) && <div className="alert alert-warning small">Note from our team: {m.reviewNote}</div>}
      {m?.status === 'PUBLISHED' && <div className="alert alert-light small">Your listing is live. Changes show right away, and our team is notified to review every update.</div>}

      {m && (
        <ul className="nav nav-tabs mb-3">
          {[['details', 'Details'], ['media', 'Photos & video'], ['coupons', 'Coupons & deals'], ['website', 'Website']].map(([k, l]) => (
            <li className="nav-item" key={k}><button className={`nav-link ${tab === k ? 'active' : ''}`} onClick={() => setTab(k)}>{l}</button></li>
          ))}
        </ul>
      )}

      {!id && <DraftFromWebsite onDraft={fill} />}
      {(!m || tab === 'details') && (
        <form onSubmit={save}>
          <BusinessFields form={form} setForm={setForm} errors={state.error?.fieldErrors} catalog={catalog} />
          <div className="d-flex flex-wrap gap-2 mt-4">
            <button className="btn btn-sun" disabled={state.busy}>{state.busy ? 'Saving…' : id ? 'Save changes' : 'Save draft'}</button>
            {canSubmit && <button type="button" className="btn btn-cactus" disabled={state.busy} onClick={submit}>Submit for review</button>}
          </div>
        </form>
      )}
      {m && tab === 'media' && <Media m={m} limits={limits} onChange={setM} />}
      {m && tab === 'coupons' && <Coupons m={m} limits={limits} onChange={setM} />}
      {m && tab === 'website' && <WebsiteHelp m={m} />}

      {state.saved && <div className="alert alert-success small mt-3 mb-0">{state.saved}</div>}
      <div className="mt-3"><ErrorBox error={state.error} /></div>
    </div>
  );
}
