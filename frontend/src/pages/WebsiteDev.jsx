import React, { useEffect, useRef, useState } from 'react';
import Hero from '../components/Hero.jsx';
import { ErrorBox, Field, Spinner, useLoad } from '../components/Common.jsx';
import { api, errorText, newId } from '../lib/api.js';
import { useAuth } from '../lib/auth.jsx';
import { useStepUp } from '../lib/stepup.jsx';
import { Link, navigate, useLocation } from '../lib/router.jsx';
import { STATE_CODES, STATES } from '../data/states.js';
import { usePlace } from '../lib/place.jsx';
import { PERSONA as ANALYST } from '../lib/persona.js';
import { BotMsg, PersonaAvatar } from '../components/BotMsg.jsx';
import { FeatureItem } from '../components/InfoTip.jsx';
import { OfferBanner, OfferPrice } from '../components/Offer.jsx';
import { OFFER, offerActive, offerCents, withPromo } from '../lib/offer.js';
import { safeUrl, useTitle } from '../lib/format.js';
import { CONSULT_BOOKING_URL } from '../config.js';

export function PackageCards({ packages, onStart }) {
  const start = p => onStart ? onStart(p) : navigate(`/website-development?package=${encodeURIComponent(p.code)}#start`);
  return (
    <div className="row g-4">
      {packages.map(p => (
        <div className="col-md-6 col-xl-3" key={p.code}>
          <div className={`price-card d-flex flex-column ${p.popular ? 'popular' : ''}`}>
            {p.popular && <span className="ribbon">Most popular</span>}
            <h3 className="h5 fw-bold mb-0">{p.name}</h3>
            <div className="small text-muted-2 mb-1">{p.pages}</div>
            {p.contactOnly
              ? <><div className="price"><span className="fs-3">{p.priceLabel}</span></div>{offerActive() && <div className="offer-note gold">{OFFER.percent}% off your quote</div>}</>
              : p.priceCents && offerActive() ? <OfferPrice cents={p.priceCents} label={p.priceLabel} />
              : <div className="price">{p.priceLabel}<small> starting</small></div>}
            <ul className="flex-grow-1">{p.features.map(f => <FeatureItem key={f} f={f} />)}</ul>
            <div className="d-grid">
              <button type="button" className={`btn ${p.popular ? 'btn-sun' : 'btn-outline-sun'}`} onClick={() => start(p)}>
                {p.contactOnly ? 'Contact us with details' : 'Start with this package'}</button>
            </div>
          </div>
        </div>
      ))}
    </div>
  );
}

const money = cents => (cents / 100).toLocaleString('en-US', { style: 'currency', currency: 'USD' });

const CONTACT_WAYS = [{ value: 'EMAIL', label: 'Email' }, { value: 'CALL', label: 'Phone call' }, { value: 'TEXT', label: 'Text message' }];
const TIMELINES = ['', 'As soon as possible', 'Within a month', '1–3 months', 'Just exploring'];

/** After a request is saved: thank-you message plus the Stripe down-payment button (if the package has one). */
function RequestSent({ result, pkg }) {
  const pay = safeUrl(withPromo(result?.downPaymentUrl));
  const total = pkg?.priceCents ? (offerActive() ? offerCents(pkg.priceCents) : pkg.priceCents) : 0;
  return (
    <div className="alert alert-success mb-0">
      <div className="fw-bold mb-1"><i className="bi bi-check-circle me-1" />Thank you, we received your request.</div>
      {pay ? (
        <>
          <p className="mb-2">The next step is the <b>50% down payment{total ? ` (${money(total / 2)})` : ''}</b> on Stripe's secure page{offerActive() ? `, with your ${OFFER.percent}% launch discount` : ''}. We start as soon as it's paid.</p>
          <a className="btn btn-sun" href={pay} target="_blank" rel="noopener noreferrer"><i className="bi bi-lock me-1" />Pay the down payment</a>
          <div className="small mt-2">Prefer to talk first? You can pay later; we'll also contact you within one business day.</div>
        </>
      ) : <p className="mb-0">We'll contact you within one business day{pkg?.contactOnly ? ' with a written quote' : ''}.</p>}
    </div>
  );
}

/** Our own website request form (saved in Postgres). Replaces the old Kajabi form. */
function WebsiteRequestForm({ pkg }) {
  const { user } = useAuth();
  const p = usePlace();
  const { verified } = useStepUp();
  const [form, setForm] = useState({
    need: 'NEW_WEBSITE', businessName: '', businessType: '', city: p.city || '', state: p.state || '', currentWebsite: '',
    pages: '', contactName: user?.fullName || '', email: user?.email || '', phone: user?.phone || '', preferredContact: 'EMAIL',
    timeline: '', notes: '', website: '',
  });
  const [state, setState] = useState({ busy: false, result: null, error: null });
  const submit = async e => {
    e.preventDefault(); setState({ busy: true, result: null, error: null });
    const body = { ...form, packageCode: pkg.code, pages: form.pages ? Number(form.pages) : null, currentWebsite: form.currentWebsite || null };
    try { setState({ busy: false, result: await verified(() => api('/api/webdev/requests', { method: 'POST', body })), error: null }); }
    catch (err) { setState({ busy: false, result: null, error: err.cancelled ? null : err }); }
  };
  if (state.result) return <RequestSent result={state.result} pkg={pkg} />;
  const errors = state.error?.fieldErrors;
  const F = props => <Field form={form} setForm={setForm} errors={errors} {...props} />;
  const needsPhone = form.preferredContact !== 'EMAIL';
  return (
    <form className="row g-3" onSubmit={submit}>
      <div className="col-12"><h3 className="h6 fw-bold mb-0">About your business</h3></div>
      {F({ label: 'I need', name: 'need', as: 'select', options: [{ value: 'NEW_WEBSITE', label: 'A new website' }, { value: 'IMPROVE_WEBSITE', label: 'To improve my website' }], col: 'col-md-6' })}
      {F({ label: 'Business name', name: 'businessName', required: true, maxLength: 140, col: 'col-md-6' })}
      {F({ label: 'Type of business', name: 'businessType', maxLength: 80, placeholder: 'Restaurant, salon, contractor, coach…', col: 'col-md-6' })}
      {F({ label: 'City', name: 'city', maxLength: 80, col: 'col-md-3' })}
      {F({ label: 'State', name: 'state', as: 'select', options: [{ value: '', label: '—' }, ...STATE_CODES.map(c => ({ value: c, label: STATES[c].name }))], col: 'col-md-3' })}
      {F({ label: form.need === 'IMPROVE_WEBSITE' ? 'Current website' : 'Current website (if any)', name: 'currentWebsite', required: form.need === 'IMPROVE_WEBSITE', maxLength: 250, placeholder: 'yourbusiness.com', col: 'col-md-6' })}
      {F({ label: 'About how many pages?', name: 'pages', type: 'number', min: 1, max: 200, col: 'col-md-3' })}
      {F({ label: 'When do you need it?', name: 'timeline', as: 'select', options: TIMELINES.map(t => ({ value: t, label: t || 'Choose' })), col: 'col-md-3' })}

      <div className="col-12"><h3 className="h6 fw-bold mb-0 mt-1">About you</h3></div>
      {F({ label: 'Your name', name: 'contactName', required: true, maxLength: 120, autoComplete: 'name', col: 'col-md-6' })}
      {F({ label: 'Email', name: 'email', type: 'email', required: true, autoComplete: 'email', col: 'col-md-6' })}
      {F({ label: needsPhone ? 'Phone' : 'Phone (optional)', name: 'phone', type: 'tel', required: needsPhone, autoComplete: 'tel', col: 'col-md-6' })}
      {F({ label: 'Contact me by', name: 'preferredContact', as: 'select', options: CONTACT_WAYS, col: 'col-md-6' })}
      {F({ label: 'Tell us about your business and goals', name: 'notes', as: 'textarea', maxLength: 3000,
        placeholder: 'What you sell or offer, who your customers are, pages you want, websites you like…' })}
      <div className="visually-hidden" aria-hidden="true"><label>Leave empty<input tabIndex={-1} autoComplete="off" value={form.website} onChange={e => setForm(f => ({ ...f, website: e.target.value }))} /></label></div>
      <div className="col-12 d-flex flex-wrap align-items-center gap-3">
        <button className="btn btn-sun" disabled={state.busy}>{state.busy ? 'Sending…' : pkg.contactOnly ? 'Request a quote' : 'Send and continue to payment'}</button>
        {!pkg.contactOnly && <span className="small text-muted-2">Next: pay the 50% down payment on Stripe's secure page.</span>}
      </div>
      {state.error && <div className="col-12"><ErrorBox error={state.error} /></div>}
    </form>
  );
}

/** The chosen package and our request form, on the same page. After sending, the visitor can pay the down payment on Stripe. */
function StartSection({ pkg, onChange, packages }) {
  return (
    <section id="start" className="info-block mt-5 start-section">
      <div className="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-3">
        <div>
          <div className="eyebrow">Start your website</div>
          <h2 className="h4 fw-bold mb-1">{pkg.name} <span className="text-muted-2 fw-normal">· {pkg.pages}</span></h2>
          {pkg.contactOnly
            ? <p className="mb-0 text-muted-2">Tell us what you need and we'll send you a written quote.</p>
            : <p className="mb-0 text-muted-2">{pkg.priceLabel} starting. Fill in the form below; after you send it, you can pay the <b>50% down payment{pkg.priceCents ? ` (${money(pkg.priceCents / 2)})` : ''}</b> on Stripe.</p>}
        </div>
        <select className="form-select w-auto" aria-label="Change package" value={pkg.code} onChange={e => onChange(e.target.value)}>
          {packages.map(p => <option key={p.code} value={p.code}>{p.name}</option>)}
        </select>
      </div>
      <WebsiteRequestForm key={pkg.code} pkg={pkg} />
    </section>
  );
}

const INTAKE_KEY = 'hb.intake';
function intakeId() {
  let id = null;
  try { id = localStorage.getItem(INTAKE_KEY); } catch { /* ignore */ }
  if (!id) { id = newId(); try { localStorage.setItem(INTAKE_KEY, id); } catch { /* ignore */ } }
  return id;
}

const SUMMARY_FIELDS = [
  ['businessName', 'Business'], ['businessType', 'Type'], ['location', 'Location'], ['need', 'Need'], ['currentWebsite', 'Current site'],
  ['goals', 'Goals'], ['pages', 'Pages'], ['features', 'Features'], ['hasLogo', 'Logo'], ['hasPhotos', 'Photos'],
  ['hasMenuOrPriceList', 'Menu / prices'], ['brandStyle', 'Style'], ['domain', 'Domain'], ['timeline', 'Timeline'],
  ['packageCode', 'Package'], ['contactName', 'Contact'], ['email', 'Email'], ['phone', 'Phone'],
];

/** AI business analyst: interviews the owner, fills a structured brief, accepts photos/menus, then submits. */
function BusinessAnalyst({ checklists }) {
  const [sessionId, setSessionId] = useState(intakeId);
  const [msgs, setMsgs] = useState([]);
  const [turn, setTurn] = useState(null);
  const [input, setInput] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [files, setFiles] = useState([]);
  const [done, setDone] = useState(null);
  const [industry, setIndustry] = useState('');
  const { verified } = useStepUp();
  const body = useRef(null);
  useEffect(() => { body.current?.scrollTo({ top: body.current.scrollHeight, behavior: 'smooth' }); }, [msgs, busy]);

  const send = async text => {
    const message = (text ?? input).trim();
    if (!message || busy) return;
    setInput(''); setError(''); setMsgs(m => [...m, { role: 'user', text: message }]); setBusy(true);
    try {
      const t = await api('/api/website-intake/chat', { method: 'POST', body: { sessionId, message } });
      setTurn(t); setMsgs(m => [...m, { role: 'bot', text: t.reply }]);
    } catch (e) { setError(errorText(e)); }
    finally { setBusy(false); }
  };
  const upload = async list => {
    setError('');
    for (const f of list) {
      const form = new FormData(); form.append('file', f);
      try { const names = await api(`/api/website-intake/${sessionId}/files`, { method: 'POST', form }); setFiles(names || []); }
      catch (e) { setError(`${f.name}: ${errorText(e)}`); }
    }
  };
  const submit = async () => {
    setBusy(true); setError('');
    try { setDone(await verified(() => api(`/api/website-intake/${sessionId}/submit`, { method: 'POST' }))); }
    catch (e) { if (!e.cancelled) setError(errorText(e)); }
    finally { setBusy(false); }
  };
  const restart = async () => {
    try { await api(`/api/website-intake/${sessionId}`, { method: 'DELETE' }); } catch { /* ignore */ }
    const id = newId(); try { localStorage.setItem(INTAKE_KEY, id); } catch { /* ignore */ }
    setSessionId(id); setMsgs([]); setTurn(null); setFiles([]); setDone(null);
  };

  const req = turn?.requirements || {};
  const chosen = checklists?.industries.find(i => i.key === industry);

  if (done) return (
    <div className="info-block text-center py-5">
      <i className="bi bi-check-circle-fill fs-1 text-success" />
      <h3 className="h4 fw-bold mt-2">Your website request is in!</h3>
      <p className="mb-1">{done.message}</p>
      <p className="small text-muted-2">We'll email you within one business day. Signed-in owners can follow it in <Link to="/portal">the portal</Link>.</p>
      <button className="btn btn-outline-sun mt-2" onClick={restart}>Start another request</button>
    </div>
  );

  return (
    <div className="row g-4">
      <div className="col-lg-7">
        <div className="card assistant">
          <div className="head d-flex align-items-center gap-2">
            <PersonaAvatar />
            <div className="flex-grow-1"><div className="fw-bold">{ANALYST.name} <span className="fw-normal opacity-75">· Business analyst</span></div><div className="small opacity-75">A 5-minute chat that writes your website brief</div></div>
            {msgs.length > 0 && <button className="btn btn-sm btn-outline-light" onClick={restart}>Start over</button>}
          </div>
          <div className="chat-body" ref={body} aria-live="polite">
            <BotMsg>Hi! This is {ANALYST.name}, HelloBizUSA's business analyst. I'll ask a few questions about your business so our designers have everything they need. First: what's your business called, and what do you do?</BotMsg>
            {msgs.map((m, i) => m.role === 'bot'
              ? <BotMsg key={i}><span style={{ whiteSpace: 'pre-wrap' }}>{m.text}</span></BotMsg>
              : <div key={i} className={`msg ${m.role}`} style={{ whiteSpace: 'pre-wrap' }}>{m.text}</div>)}
            {busy && <BotMsg typing />}
          </div>
          <div className="p-2 border-top bg-white">
            {turn?.quickReplies?.length > 0 && (
              <div className="d-flex flex-wrap gap-1 mb-2">{turn.quickReplies.slice(0, 4).map(q => <button key={q} className="cat-chip small" disabled={busy} onClick={() => send(q)}>{q}</button>)}</div>
            )}
            {turn?.askForUploads && (
              <div className="alert alert-light small py-2 mb-2"><i className="bi bi-paperclip me-1" />You can attach your logo, photos or a menu / price list (images or PDF, up to 10 MB each).</div>
            )}
            <form className="input-group" onSubmit={e => { e.preventDefault(); send(); }}>
              <label className="btn btn-light mb-0" title="Attach photos, logo or menu">
                <i className="bi bi-paperclip" /><input type="file" hidden multiple accept="image/jpeg,image/png,image/webp,application/pdf" onChange={e => { upload([...e.target.files]); e.target.value = ''; }} />
              </label>
              <input className="form-control" maxLength={1500} placeholder="Type your answer…" aria-label="Answer the business analyst" value={input} onChange={e => setInput(e.target.value)} />
              <button className="btn btn-sun" disabled={busy || !input.trim()} aria-label="Send"><i className="bi bi-send-fill" /></button>
            </form>
            {files.length > 0 && <div className="small mt-2"><i className="bi bi-files me-1" />Attached: {files.join(', ')}</div>}
          </div>
        </div>
        <ErrorBox error={error} />
      </div>
      <div className="col-lg-5">
        <div className="info-block mb-3">
          <div className="d-flex justify-content-between"><span className="fw-bold">Your brief</span><span className="small">{turn?.completeness ?? 0}% complete</span></div>
          <div className="progress my-2" style={{ height: 8 }} role="progressbar" aria-valuenow={turn?.completeness ?? 0} aria-valuemin={0} aria-valuemax={100}>
            <div className="progress-bar bg-sun" style={{ width: `${turn?.completeness ?? 0}%` }} />
          </div>
          <dl className="brief small mb-2">
            {SUMMARY_FIELDS.filter(([k]) => req[k] && (!Array.isArray(req[k]) || req[k].length)).map(([k, l]) => (
              <React.Fragment key={k}><dt>{l}</dt><dd>{Array.isArray(req[k]) ? req[k].join(', ') : req[k]}</dd></React.Fragment>
            ))}
          </dl>
          {!turn && <div className="small text-muted-2">Answers appear here as you chat.</div>}
          <button className="btn btn-sun w-100" disabled={!turn?.readyToSubmit || busy} onClick={submit}>
            {turn?.readyToSubmit ? 'Send my website request' : 'Keep chatting to finish your brief'}
          </button>
        </div>
        {checklists && (
          <div className="info-block">
            <div className="fw-bold mb-1">What to have ready</div>
            <select className="form-select form-select-sm mb-2" aria-label="Type of business" value={industry} onChange={e => setIndustry(e.target.value)}>
              <option value="">Every business</option>
              {checklists.industries.map(i => <option key={i.key} value={i.key}>{i.label}</option>)}
            </select>
            <ul className="small ps-3 mb-0">
              {(chosen ? chosen.documentsToCollect : checklists.everyBusiness).map(x => <li key={x}>{x}</li>)}
            </ul>
            {chosen?.complianceNotes?.length > 0 && <div className="alert alert-warning small mt-2 mb-0"><b>Note:</b> {chosen.complianceNotes.join(' ')}</div>}
          </div>
        )}
      </div>
    </div>
  );
}

function QuickForm({ packages }) {
  const { user } = useAuth();
  const [form, setForm] = useState({ packageCode: 'UP_TO_5', need: 'NEW_WEBSITE', businessName: '', contactName: user?.fullName || '', email: user?.email || '', phone: user?.phone || '', currentWebsite: '', notes: '' });
  const [state, setState] = useState({ busy: false, result: null, error: null });
  const { verified } = useStepUp();
  const submit = async e => {
    e.preventDefault(); setState({ busy: true, result: null, error: null });
    try { setState({ busy: false, result: await verified(() => api('/api/webdev/requests', { method: 'POST', body: { ...form, currentWebsite: form.currentWebsite || null } })), error: null }); }
    catch (err) { setState({ busy: false, result: null, error: err.cancelled ? null : err }); }
  };
  if (state.result) return <RequestSent result={state.result} pkg={packages.find(p => p.code === form.packageCode)} />;
  const errors = state.error?.fieldErrors;
  return (
    <form className="row g-3" onSubmit={submit}>
      <Field label="Package" name="packageCode" as="select" options={packages.map(p => ({ value: p.code, label: `${p.name} (${p.priceLabel})` }))} form={form} setForm={setForm} col="col-md-6" />
      <Field label="I need" name="need" as="select" options={[{ value: 'NEW_WEBSITE', label: 'A new website' }, { value: 'IMPROVE_WEBSITE', label: 'To improve my website' }]} form={form} setForm={setForm} col="col-md-6" />
      <Field label="Business name" name="businessName" required form={form} setForm={setForm} errors={errors} col="col-md-6" />
      <Field label="Your name" name="contactName" required form={form} setForm={setForm} errors={errors} col="col-md-6" />
      <Field label="Email" name="email" type="email" required form={form} setForm={setForm} errors={errors} col="col-md-6" />
      <Field label="Phone" name="phone" type="tel" form={form} setForm={setForm} errors={errors} col="col-md-6" />
      {form.need === 'IMPROVE_WEBSITE' && <Field label="Current website" name="currentWebsite" type="url" placeholder="https://" form={form} setForm={setForm} errors={errors} />}
      <Field label="Tell us about your business and goals" name="notes" as="textarea" maxLength={3000} form={form} setForm={setForm} errors={errors} />
      <div className="col-12"><button className="btn btn-sun" disabled={state.busy}>{state.busy ? 'Sending…' : 'Send request'}</button></div>
      {state.error && <div className="col-12"><ErrorBox error={state.error} /></div>}
    </form>
  );
}

export default function WebsiteDev() {
  useTitle('Website development');
  const packages = useLoad(() => api('/api/webdev/packages'), []);
  const checklists = useLoad(() => api('/api/website-intake/checklists'), []);
  const [showForm, setShowForm] = useState(false);
  const { query } = useLocation();
  const [chosen, setChosen] = useState(query.get('package'));
  const pkg = packages.data?.find(p => p.code === chosen);
  useEffect(() => {
    if (pkg) requestAnimationFrame(() => document.getElementById('start')?.scrollIntoView({ behavior: 'smooth', block: 'start' }));
  }, [pkg?.code]);
  return (
    <>
      <Hero compact eyebrow="Website development" title="A website that brings customers to your door">
        <p className="lead mb-0">Mobile-friendly, fast and ready for Google and AI search. Pick a package, tell us about your business, then pay a 50% down payment to get started.</p>
        {safeUrl(CONSULT_BOOKING_URL) && (
          <div className="mt-3 d-flex flex-wrap align-items-center gap-2">
            <a className="btn btn-sun btn-lg" href={safeUrl(CONSULT_BOOKING_URL)} target="_blank" rel="noopener noreferrer">
              <i className="bi bi-calendar-check me-2" />Book a free website consultation</a>
            <span className="small">15 minutes, no cost, no obligation.</span>
          </div>
        )}
      </Hero>
      <div className="container py-5">
        <OfferBanner />
        {packages.loading ? <Spinner /> : <><ErrorBox error={packages.error} onRetry={packages.reload} />{packages.data && <PackageCards packages={packages.data} onStart={p => setChosen(p.code)} />}</>}
        <p className="small text-muted-2 text-center mt-3">Choose a package to open the request form below. After you send it, you can pay a 50% down payment on Stripe's secure page. Hosting and domain are quoted separately.</p>
        {pkg && <StartSection pkg={pkg} packages={packages.data} onChange={setChosen} />}

        <div className="text-center mt-5 mb-4">
          <div className="eyebrow">Not sure what you need?</div>
          <h2 className="section-title">Chat with our AI business analyst</h2>
          <p className="text-muted-2">It asks the right questions for your type of business (restaurant, salon, contractor, clinic, coach…) and sends our team a complete brief.</p>
        </div>
        <BusinessAnalyst checklists={checklists.data} />

        <div className="text-center mt-4">
          <button className="btn btn-link" onClick={() => setShowForm(s => !s)}>{showForm ? 'Hide the form' : 'Prefer a short form instead?'}</button>
        </div>
        {showForm && packages.data && <div className="info-block mt-2"><QuickForm packages={packages.data} /></div>}
      </div>
    </>
  );
}
