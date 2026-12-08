import React, { useState } from 'react';
import { Empty, ErrorBox, Field, Spinner, useLoad } from '../../components/Common.jsx';
import RequestThread, { StatusBadge } from '../../components/RequestThread.jsx';
import { PlanCards } from '../Pricing.jsx';
import BusinessEditor from './BusinessEditor.jsx';
import ChangePasswordForm from '../../components/ChangePasswordForm.jsx';
import { api, errorText } from '../../lib/api.js';
import { useAuth } from '../../lib/auth.jsx';
import { useStepUp } from '../../lib/stepup.jsx';
import { usePhoneCodes } from '../../lib/authSettings.js';
import { Link, NavLink, Redirect, navigate, useLocation } from '../../lib/router.jsx';
import { withPromo } from '../../lib/offer.js';
import { fmtDate, fmtDateTime, label, safeUrl, useTitle } from '../../lib/format.js';

function Shell({ children }) {
  const { user } = useAuth();
  return (
    <div className="container py-4">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div><div className="eyebrow">Owner portal</div><h1 className="h3 fw-bold mb-0">Hi {user.fullName?.split(' ')[0] || 'there'}</h1></div>
        <nav className="nav nav-pills gap-1">
          <NavLink exact to="/portal" className="nav-link">Overview</NavLink>
          <NavLink to="/portal/requests" className="nav-link">Requests</NavLink>
          <NavLink to="/portal/plan" className="nav-link">Plan</NavLink>
          <NavLink to="/portal/profile" className="nav-link">Profile</NavLink>
        </nav>
      </div>
      {children}
    </div>
  );
}

function VerifyBanner() {
  const { user } = useAuth();
  const { verifyNow } = useStepUp();
  const phoneCodes = usePhoneCodes();
  const fresh = user.verifiedUntil && new Date(user.verifiedUntil) > new Date();
  const done = user.emailVerified && (user.phoneVerified || !phoneCodes);
  const what = phoneCodes ? 'email and phone' : 'email';
  if (done && fresh) return null;
  const start = () => verifyNow().catch(() => {});
  return (
    <div className="alert alert-warning d-flex flex-wrap align-items-center gap-2">
      <i className="bi bi-shield-lock fs-5" />
      <div className="flex-grow-1 small">
        {done
          ? `For your security, confirm your ${what} before uploading or sending requests (valid for 30 minutes).`
          : `Please confirm your ${what}. We use it to verify your business and to reach you about requests.`}
      </div>
      <button className="btn btn-sm btn-dark" onClick={start}>Verify now</button>
    </div>
  );
}

function Overview() {
  const { user } = useAuth();
  const { query } = useLocation();
  const biz = useLoad(() => api('/api/owner/businesses'), []);
  const reqs = useLoad(() => api('/api/owner/requests'), []);
  const open = reqs.data?.filter(r => !['COMPLETED', 'CANCELLED'].includes(r.status)) || [];
  return (
    <>
      {query.get('welcome') && <div className="alert alert-success">Welcome to HelloBizUSA! Start by adding your business below.</div>}
      <VerifyBanner />
      <div className="row g-4">
        <div className="col-lg-7">
          <div className="info-block">
            <div className="d-flex justify-content-between align-items-center mb-2">
              <h2 className="h5 fw-bold mb-0">My businesses</h2>
              <Link to="/portal/new" className="btn btn-sm btn-sun"><i className="bi bi-plus-lg me-1" />Add business</Link>
            </div>
            {biz.loading ? <Spinner /> : <ErrorBox error={biz.error} onRetry={biz.reload} />}
            {biz.data?.length === 0 && <Empty icon="bi-shop" title="No businesses yet">Add yours, or find it in the directory and press "Claim this business".</Empty>}
            {biz.data?.map(m => (
              <div key={m.detail.card.id} className="biz-row">
                <div className="flex-grow-1">
                  <div className="fw-semibold">{m.detail.card.name}</div>
                  <div className="small text-muted-2">{m.detail.card.category} · {m.detail.card.city}, {m.detail.card.state}</div>
                  {m.reviewNote && ['REJECTED', 'SUSPENDED'].includes(m.status) && <div className="small text-danger">Note from our team: {m.reviewNote}</div>}
                </div>
                <StatusBadge status={m.status} />
                {m.status === 'PUBLISHED' && <Link className="btn btn-sm btn-light" to={`/business/${m.detail.card.id}`}>View</Link>}
                <Link className="btn btn-sm btn-outline-sun" to={`/portal/businesses/${m.detail.card.id}`}>Edit</Link>
              </div>
            ))}
          </div>
        </div>
        <div className="col-lg-5">
          <div className="info-block mb-3">
            <div className="d-flex justify-content-between"><h2 className="h5 fw-bold">Your plan</h2><Link to="/portal/plan" className="small">Switch plan</Link></div>
            <div className="fs-4 fw-bold">{label(user.plan)}</div>
          </div>
          <div className="info-block">
            <div className="d-flex justify-content-between align-items-center mb-2">
              <h2 className="h5 fw-bold mb-0">Open requests</h2><Link to="/portal/requests" className="small">All requests</Link>
            </div>
            {reqs.loading && <Spinner />}
            {reqs.data && open.length === 0 && <div className="small text-muted-2">Nothing open right now.</div>}
            {open.slice(0, 5).map(r => (
              <Link key={r.id} to={`/portal/requests/${r.id}`} className="req-row">
                <span className="font-monospace small">{r.number}</span><span className="flex-grow-1 text-truncate">{r.title}</span><StatusBadge status={r.status} />
              </Link>
            ))}
          </div>
        </div>
      </div>
    </>
  );
}

function NewRequest({ businesses, onCreated }) {
  const { verified } = useStepUp();
  const [form, setForm] = useState({ type: 'UPDATE_REQUEST', title: '', body: '', businessId: '' });
  const [state, setState] = useState({ busy: false, error: null });
  const submit = async e => {
    e.preventDefault(); setState({ busy: true, error: null });
    try {
      const r = await verified(() => api('/api/owner/requests', { method: 'POST', body: { ...form, businessId: form.businessId || null } }));
      onCreated(r);
    } catch (err) { setState({ busy: false, error: err.cancelled ? null : err }); }
  };
  return (
    <form className="row g-3" onSubmit={submit}>
      <Field label="Type" name="type" as="select" options={[{ value: 'UPDATE_REQUEST', label: 'Update my listing' }, { value: 'GENERAL', label: 'Question / other' }]} form={form} setForm={setForm} col="col-md-6" />
      <Field label="Business" name="businessId" as="select"
        options={[{ value: '', label: businesses?.length ? 'Not about one business' : 'No businesses yet' }, ...(businesses || []).map(m => ({ value: m.detail.card.id, label: m.detail.card.name }))]}
        help={businesses?.length ? undefined : 'Add or claim your business first to pick it here. You can still send this request.'}
        form={form} setForm={setForm} col="col-md-6" />
      <Field label="Subject" name="title" required maxLength={140} form={form} setForm={setForm} errors={state.error?.fieldErrors} />
      <Field label="Details" name="body" as="textarea" required maxLength={4000} form={form} setForm={setForm} errors={state.error?.fieldErrors} />
      <div className="col-12"><button className="btn btn-sun" disabled={state.busy}>{state.busy ? 'Sending…' : 'Send request'}</button></div>
      {state.error && <div className="col-12"><ErrorBox error={state.error} /></div>}
    </form>
  );
}

function Requests() {
  const reqs = useLoad(() => api('/api/owner/requests'), []);
  const biz = useLoad(() => api('/api/owner/businesses'), []);
  const [creating, setCreating] = useState(false);
  return (
    <div className="info-block">
      <div className="d-flex justify-content-between align-items-center mb-3">
        <h2 className="h5 fw-bold mb-0">Requests</h2>
        <button className="btn btn-sm btn-sun" onClick={() => setCreating(c => !c)}>{creating ? 'Close' : 'New request'}</button>
      </div>
      {creating && <div className="mb-4"><NewRequest businesses={biz.data} onCreated={r => navigate(`/portal/requests/${r.id}`)} /></div>}
      {reqs.loading ? <Spinner /> : <ErrorBox error={reqs.error} onRetry={reqs.reload} />}
      {reqs.data?.length === 0 && <Empty icon="bi-inbox" title="No requests yet">Every listing review, update, website project or plan change gets a request number here.</Empty>}
      {reqs.data?.length > 0 && (
        <div className="table-responsive">
          <table className="table align-middle">
            <thead><tr><th>Number</th><th>Request</th><th>Status</th><th>Updated</th><th>Result</th></tr></thead>
            <tbody>
              {reqs.data.map(r => (
                <tr key={r.id} className="clickable" onClick={() => navigate(`/portal/requests/${r.id}`)}>
                  <td className="font-monospace">{r.number}</td>
                  <td><Link to={`/portal/requests/${r.id}`}>{r.title}</Link><div className="small text-muted-2">{label(r.type)}</div></td>
                  <td><StatusBadge status={r.status} /></td>
                  <td className="small">{fmtDate(r.updatedAt)}</td>
                  <td>{r.status === 'COMPLETED' && safeUrl(r.completionLink) ? <a href={safeUrl(r.completionLink)} target="_blank" rel="noopener noreferrer" onClick={e => e.stopPropagation()}>Open <i className="bi bi-box-arrow-up-right" /></a> : <span className="text-muted-2">—</span>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function RequestPage({ id }) {
  const { verified } = useStepUp();
  const r = useLoad(() => api(`/api/owner/requests/${id}`), [id]);
  if (r.loading) return <Spinner />;
  if (r.error) return <ErrorBox error={r.error.status === 404 ? 'Request not found.' : r.error} />;
  return (
    <div className="info-block">
      <Link to="/portal/requests" className="small">← All requests</Link>
      <div className="mt-2">
        <RequestThread request={r.data} onReply={async body => r.setData(await verified(() => api(`/api/owner/requests/${id}/messages`, { method: 'POST', body: { body } })))} />
      </div>
      <div className="small text-muted-2 mt-3">Opened {fmtDateTime(r.data.createdAt)}. We also email you when our team replies.</div>
    </div>
  );
}

function PlanPage() {
  const { user, refresh } = useAuth();
  const { verified } = useStepUp();
  const { query } = useLocation();
  const plans = useLoad(() => api('/api/plans'), []);
  const [busy, setBusy] = useState(null);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const wanted = query.get('plan');
  const choose = async p => {
    setBusy(p.plan); setError(''); setResult(null);
    try {
      const r = await verified(() => api('/api/owner/plan-change', { method: 'POST', body: { plan: p.plan } }));
      setResult(r); await refresh(); plans.reload();
    } catch (e) { if (!e.cancelled) setError(errorText(e)); }
    finally { setBusy(null); }
  };
  return (
    <div className="info-block">
      <h2 className="h5 fw-bold">Switch plan</h2>
      <p className="small text-muted-2">Upgrades start as soon as your payment goes through (pay with this account's email). Downgrades apply at the end of your billing month.</p>
      {wanted && !result && <div className="alert alert-info small">You picked <b>{label(wanted)}</b>. Press its button below to continue.</div>}
      {result && (
        <div className="alert alert-success">
          <div>{result.message}</div>
          {result.upgrade && safeUrl(result.paymentUrl) && <a className="btn btn-sun btn-sm mt-2" href={safeUrl(withPromo(result.paymentUrl, user))} target="_blank" rel="noopener noreferrer"><i className="bi bi-credit-card me-1" />Pay securely with Stripe</a>}
        </div>
      )}
      {error && <div className="alert alert-danger">{error}</div>}
      {plans.loading ? <Spinner /> : plans.data && <PlanCards plans={plans.data} onChoose={choose} busyPlan={busy} />}
    </div>
  );
}

function Profile() {
  const phoneCodes = usePhoneCodes();
  const { user, setUser } = useAuth();
  const [form, setForm] = useState({ fullName: user.fullName || '', phone: user.phone || '' });
  const [state, setState] = useState({ busy: false, error: null, saved: false });
  const submit = async e => {
    e.preventDefault(); setState({ busy: true, error: null, saved: false });
    try { setUser(await api('/api/auth/me', { method: 'PUT', body: form })); setState({ busy: false, error: null, saved: true }); }
    catch (err) { setState({ busy: false, error: err, saved: false }); }
  };
  return (
    <div className="info-block" style={{ maxWidth: 620 }}>
      <h2 className="h5 fw-bold">Profile</h2>
      <p className="small">{user.email} {user.emailVerified ? <span className="vok"><i className="bi bi-patch-check-fill" /> verified</span> : <span className="text-muted-2">(not verified)</span>}</p>
      <form className="row g-3" onSubmit={submit}>
        <Field label="Full name" name="fullName" form={form} setForm={setForm} errors={state.error?.fieldErrors} />
        <Field label="Mobile phone" name="phone" type="tel" form={form} setForm={setForm} errors={state.error?.fieldErrors}
          help={!phoneCodes ? 'Our team will call this number to confirm it before your listing is approved.' : user.phoneVerified ? 'Changing your phone means verifying it again.' : 'Not verified yet.'} />
        <div className="col-12"><button className="btn btn-sun" disabled={state.busy}>Save</button>{state.saved && <span className="ms-2 small vok">Saved</span>}</div>
        {state.error && <div className="col-12"><ErrorBox error={state.error} /></div>}
      </form>
      <hr className="my-4" />
      <h2 className="h5 fw-bold">Password</h2>
      <p className="small text-muted-2">We'll ask for {phoneCodes ? 'your email and phone codes' : 'a code from your email'} too. Changing it signs you out on your other devices.</p>
      <ChangePasswordForm />
    </div>
  );
}

export default function Portal({ params }) {
  const { user, ready, isAdmin } = useAuth();
  const { path } = useLocation();
  useTitle('Owner portal');
  if (!ready) return <Spinner />;
  if (!user) return <Redirect to={`/login?next=${encodeURIComponent(path)}`} />;
  if (isAdmin) return <Redirect to="/admin" />;
  const [section, id] = [params.section, params.id];
  let page;
  if (!section) page = <Overview />;
  else if (section === 'new') page = <BusinessEditor />;
  else if (section === 'businesses' && id) page = <BusinessEditor id={id} />;
  else if (section === 'requests' && id) page = <RequestPage id={id} />;
  else if (section === 'requests') page = <Requests />;
  else if (section === 'plan') page = <PlanPage />;
  else if (section === 'profile') page = <Profile />;
  else page = <Redirect to="/portal" />;
  return <Shell>{page}</Shell>;
}
