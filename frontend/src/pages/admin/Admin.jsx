import React, { useEffect, useState } from 'react';
import BusinessFields, { EMPTY_BUSINESS, formFromManage, formToApi } from '../../components/BusinessFields.jsx';
import { Empty, ErrorBox, Field, Pager, Spinner, pageTotal, useLoad } from '../../components/Common.jsx';
import RequestThread, { StatusBadge } from '../../components/RequestThread.jsx';
import { api, errorText } from '../../lib/api.js';
import { useAuth } from '../../lib/auth.jsx';
import { Link, NavLink, Redirect, navigate, useLocation } from '../../lib/router.jsx';
import { fmtDate, fmtDateTime, label, safeUrl, telHref, useTitle } from '../../lib/format.js';
import { STATE_CODES } from '../../data/states.js';
import ChangePasswordForm from '../../components/ChangePasswordForm.jsx';

const SECTIONS = [
  ['', 'Dashboard', 'bi-speedometer2'], ['alerts', 'Alerts', 'bi-bell'], ['businesses', 'Businesses', 'bi-shop'],
  ['outreach', 'Call list', 'bi-telephone-outbound'], ['import', 'CSV import', 'bi-filetype-csv'], ['requests', 'Requests', 'bi-inbox'],
  ['owners', 'Owners & plans', 'bi-people'], ['reviews', 'Ratings', 'bi-star'], ['messages', 'Messages', 'bi-envelope'], ['website-requests', 'Website leads', 'bi-window-sidebar'], ['ai', 'AI index', 'bi-cpu'], ['account', 'My account', 'bi-key'],
];
const OUTREACH = ['NOT_CONTACTED', 'CONTACTED', 'VERIFIED_BY_PHONE', 'VERIFIED_BY_EMAIL', 'CLAIMED', 'DECLINED'];

function useQueryState(key, initial) {
  const { query, path } = useLocation();
  const value = query.get(key) ?? initial;
  const set = v => { const q = new URLSearchParams(query); v ? q.set(key, v) : q.delete(key); if (key !== 'page') q.delete('page'); navigate(`${path}?${q}`); };
  return [value, set];
}

function AlertBell() {
  const [n, setN] = useState(0);
  useEffect(() => {
    const load = () => api('/api/admin/alerts/unread-count').then(r => setN(r.unread)).catch(() => {});
    load(); const t = setInterval(load, 60000); return () => clearInterval(t);
  }, []);
  return (
    <Link to="/admin/alerts" className="btn btn-light position-relative" aria-label={`${n} unread alerts`}>
      <i className="bi bi-bell" />{n > 0 && <span className="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger">{n}</span>}
    </Link>
  );
}

function Dashboard() {
  const stats = useLoad(() => api('/api/admin/stats'), []);
  const alerts = useLoad(() => api('/api/admin/alerts', { query: { unreadOnly: true } }), []);
  const newMsgs = useLoad(() => api('/api/admin/contact-messages/new-count'), []);
  const newLeads = useLoad(() => api('/api/admin/website-requests/new-count'), []);
  const s = stats.data;
  return (
    <>
      {stats.loading ? <Spinner /> : <ErrorBox error={stats.error} />}
      {s && (
        <div className="row g-3 mb-4">
          {[['Published', s.businessesByStatus?.PUBLISHED || 0, 'bi-shop', '/admin/businesses?status=PUBLISHED'],
            ['Waiting for review', s.businessesByStatus?.PENDING_REVIEW || 0, 'bi-hourglass-split', '/admin/businesses?status=PENDING_REVIEW'],
            ['Open requests', s.openRequests, 'bi-inbox', '/admin/requests'],
            ['Owner accounts', s.owners, 'bi-people', '/admin/owners'],
            ['Ratings', s.reviews, 'bi-star', '/admin/reviews'],
            ['New messages', newMsgs.data?.count ?? '…', 'bi-envelope', '/admin/messages?status=NEW'],
            ['New website leads', newLeads.data?.count ?? '…', 'bi-window-sidebar', '/admin/website-requests?status=NEW']].map(([t, v, i, to]) => (
            <div className="col-6 col-lg" key={t}><Link to={to} className="stat-tile"><i className={`bi ${i}`} /><div className="v">{v}</div><div className="t">{t}</div></Link></div>
          ))}
        </div>
      )}
      <div className="info-block">
        <div className="d-flex justify-content-between"><h2 className="h5 fw-bold">New alerts</h2><Link to="/admin/alerts" className="small">All alerts</Link></div>
        <AlertList data={alerts.data} reload={alerts.reload} />
      </div>
    </>
  );
}

function AlertList({ data, reload }) {
  if (!data) return <Spinner />;
  if (!data.length) return <div className="small text-muted-2">You're all caught up.</div>;
  const open = async a => { await api(`/api/admin/alerts/${a.id}/read`, { method: 'POST' }).catch(() => {}); if (a.link?.startsWith('/')) navigate(a.link); else reload(); };
  return data.map(a => (
    <button key={a.id} className={`alert-row ${a.read ? '' : 'unread'}`} onClick={() => open(a)}>
      <div className="d-flex justify-content-between gap-2"><b className="text-start">{a.title}</b><span className="small text-muted-2 text-nowrap">{fmtDateTime(a.createdAt)}</span></div>
      {a.body && <div className="small text-start text-muted-2" style={{ whiteSpace: 'pre-wrap' }}>{a.body.slice(0, 400)}</div>}
    </button>
  ));
}

function Alerts() {
  const [unread, setUnread] = useState(false);
  const alerts = useLoad(() => api('/api/admin/alerts', { query: { unreadOnly: unread } }), [unread]);
  return (
    <div className="info-block">
      <div className="d-flex flex-wrap gap-2 align-items-center mb-3">
        <h2 className="h5 fw-bold mb-0 flex-grow-1">Alerts</h2>
        <div className="form-check form-switch mb-0"><input id="unread" className="form-check-input" type="checkbox" checked={unread} onChange={e => setUnread(e.target.checked)} /><label htmlFor="unread" className="form-check-label small">Unread only</label></div>
        <button className="btn btn-sm btn-light" onClick={() => api('/api/admin/alerts/read-all', { method: 'POST' }).then(alerts.reload)}>Mark all read</button>
      </div>
      <AlertList data={alerts.data} reload={alerts.reload} />
    </div>
  );
}

function Businesses() {
  const [status, setStatus] = useQueryState('status', 'PENDING_REVIEW');
  const [state, setState] = useQueryState('state', '');
  const [page, setPage] = useQueryState('page', '0');
  const [q, setQ] = useQueryState('q', '');
  const [text, setText] = useState(q);
  const list = useLoad(() => api('/api/admin/businesses', { query: { status: status === 'ALL' ? '' : status, state, q, page } }), [status, state, q, page]);
  return (
    <div className="info-block">
      <div className="d-flex flex-wrap gap-2 align-items-center mb-3">
        <h2 className="h5 fw-bold mb-0 flex-grow-1">Businesses</h2>
        <Link to="/admin/businesses/new" className="btn btn-sm btn-sun"><i className="bi bi-plus-lg me-1" />Add business</Link>
      </div>
      <div className="row g-2 mb-3">
        <div className="col-md-3"><select className="form-select form-select-sm" aria-label="Status" value={status} onChange={e => setStatus(e.target.value)}>
          {['PENDING_REVIEW', 'PUBLISHED', 'DRAFT', 'REJECTED', 'SUSPENDED', 'ALL'].map(s => <option key={s} value={s}>{label(s)}</option>)}</select></div>
        <div className="col-md-2"><select className="form-select form-select-sm" aria-label="State" value={state} onChange={e => setState(e.target.value)}>
          <option value="">All states</option>{STATE_CODES.map(c => <option key={c}>{c}</option>)}</select></div>
        <form className="col-md-7 input-group input-group-sm" onSubmit={e => { e.preventDefault(); setQ(text); }}>
          <input className="form-control" placeholder="Search name or city" value={text} onChange={e => setText(e.target.value)} aria-label="Search" /><button className="btn btn-outline-secondary">Search</button>
        </form>
      </div>
      {list.loading ? <Spinner /> : <ErrorBox error={list.error} onRetry={list.reload} />}
      {list.data && (pageTotal(list.data) === 0 ? <Empty title="Nothing here" icon="bi-check2-circle" /> : (
        <div className="table-responsive"><table className="table table-sm align-middle">
          <thead><tr><th>Name</th><th>Place</th><th>Status</th><th>Source</th><th>Updated</th></tr></thead>
          <tbody>{list.data.content.map(m => (
            <tr key={m.detail.card.id} className="clickable" onClick={() => navigate(`/admin/businesses/${m.detail.card.id}`)}>
              <td><Link to={`/admin/businesses/${m.detail.card.id}`}>{m.detail.card.name}</Link><div className="small text-muted-2">{m.detail.card.category}</div></td>
              <td className="small">{m.detail.card.city}, {m.detail.card.state}</td>
              <td><StatusBadge status={m.status} /></td>
              <td className="small">{m.ownerId ? 'Owner' : m.detail.sourceName || 'Team'}</td>
              <td className="small">{fmtDate(m.updatedAt)}</td>
            </tr>))}</tbody>
        </table></div>
      ))}
      <Pager page={list.data} onPage={n => setPage(String(n))} />
    </div>
  );
}

function stripPrefix(fields, prefix) {
  if (!fields) return null;
  return Object.fromEntries(Object.entries(fields).map(([k, v]) => [k.startsWith(prefix) ? k.slice(prefix.length) : k, v]));
}

function BusinessAdmin({ id }) {
  const isNew = id === 'new';
  const [catalog, setCatalog] = useState(null);
  const [m, setM] = useState(null);
  const [form, setForm] = useState({ ...EMPTY_BUSINESS, registrationState: '', entityType: '' });
  const [source, setSource] = useState({ sourceName: '', sourceUrl: '', publishNow: true });
  const [reason, setReason] = useState('');
  const [outreach, setOutreach] = useState({ status: 'CONTACTED', note: '' });
  const [st, setSt] = useState({ loading: !isNew, busy: false, error: null, msg: '' });
  useEffect(() => { api('/api/businesses/catalog').then(setCatalog).catch(() => {}); }, []);
  useEffect(() => {
    if (isNew) return;
    api(`/api/admin/businesses/${id}`).then(x => { setM(x); setForm(formFromManage(x)); setOutreach(o => ({ ...o, status: x.outreachStatus })); setSt(s => ({ ...s, loading: false })); })
      .catch(error => setSt(s => ({ ...s, loading: false, error })));
  }, [id, isNew]);
  const run = async (fn, msg) => {
    setSt(s => ({ ...s, busy: true, error: null, msg: '' }));
    try { const x = await fn(); if (x?.detail) { setM(x); setForm(formFromManage(x)); } setSt(s => ({ ...s, busy: false, msg })); return x; }
    catch (error) { setSt(s => ({ ...s, busy: false, error })); return null; }
  };
  const save = async e => {
    e.preventDefault();
    if (isNew) {
      const x = await run(() => api('/api/admin/businesses', { method: 'POST', body: { business: formToApi(form), ...source } }), 'Business added.');
      if (x) navigate(`/admin/businesses/${x.detail.card.id}`, { replace: true });
    } else run(() => api(`/api/admin/businesses/${id}`, { method: 'PUT', body: formToApi(form) }), 'Saved.');
  };
  if (st.loading) return <Spinner />;
  if (!isNew && !m) return <ErrorBox error={st.error || 'Not found'} />;
  const card = m?.detail.card;
  const errors = stripPrefix(st.error?.fieldErrors, 'business.');
  return (
    <div className="row g-4">
      <div className="col-xl-8">
        <div className="info-block">
          <div className="d-flex flex-wrap align-items-center gap-2 mb-3">
            <Link to="/admin/businesses" className="small">← Businesses</Link>
            <h2 className="h5 fw-bold mb-0 ms-2 flex-grow-1">{isNew ? 'Add a business' : card.name}</h2>
            {m && <StatusBadge status={m.status} />}
            {m?.status === 'PUBLISHED' && <Link to={`/business/${card.id}`} className="btn btn-sm btn-light">Public page</Link>}
          </div>
          <form onSubmit={save}>
            {isNew && (
              <div className="row g-3 mb-4">
                <div className="col-12 small text-muted-2">Only add businesses you found in a public source (official website, chamber, news, the owner). Record the source so the listing shows "Listed from public sources" and can be checked.</div>
                <Field label="Source name" name="sourceName" placeholder="Business website / Phoenix New Times" required form={source} setForm={setSource} col="col-md-6" />
                <Field label="Source URL" name="sourceUrl" type="url" required form={source} setForm={setSource} col="col-md-6" />
                <Field label="Publish now (otherwise saved for review)" name="publishNow" type="checkbox" form={source} setForm={setSource} />
              </div>
            )}
            <BusinessFields form={form} setForm={setForm} errors={errors} catalog={catalog} />
            <button className="btn btn-sun mt-4" disabled={st.busy}>{isNew ? 'Add business' : 'Save changes'}</button>
          </form>
          {st.msg && <div className="alert alert-success small mt-3 mb-0">{st.msg}</div>}
          <div className="mt-3"><ErrorBox error={st.error} /></div>
        </div>
      </div>
      {m && (
        <div className="col-xl-4">
          <div className="info-block mb-3">
            <h3 className="h6 fw-bold">Review</h3>
            <dl className="brief small">
              <dt>Owner</dt><dd>{m.ownerId ? 'Owner account' : 'Added by team'}</dd>
              <dt>Legal name</dt><dd>{m.legalName || '—'}</dd>
              <dt>Registration</dt><dd>{m.registrationState || '—'} {m.registrationNumber || ''} {m.entityType ? `(${m.entityType})` : ''}</dd>
              <dt>Source</dt><dd>{safeUrl(m.detail.sourceUrl) ? <a href={safeUrl(m.detail.sourceUrl)} target="_blank" rel="noopener noreferrer">{m.detail.sourceName || 'link'}</a> : m.detail.sourceName || '—'}</dd>
              <dt>Created</dt><dd>{fmtDate(m.createdAt)}</dd>
              {m.claimOwnerId && <><dt>Claim</dt><dd>Claim requested: see Requests</dd></>}
            </dl>
            <p className="small text-muted-2">Check the registration number on the state's business registry before approving.</p>
            <textarea className="form-control form-control-sm mb-2" rows={2} placeholder="Reason (sent to the owner when rejecting or suspending)" value={reason} onChange={e => setReason(e.target.value)} aria-label="Reason" />
            <div className="d-flex flex-wrap gap-2">
              {m.status !== 'PUBLISHED' && <button className="btn btn-sm btn-success" disabled={st.busy} onClick={() => run(() => api(`/api/admin/businesses/${id}/approve`, { method: 'POST' }), 'Approved and published. The owner was notified.')}>Approve &amp; publish</button>}
              {m.status === 'PENDING_REVIEW' && <button className="btn btn-sm btn-outline-danger" disabled={st.busy || !reason} onClick={() => run(() => api(`/api/admin/businesses/${id}/reject`, { method: 'POST', body: { reason } }), 'Rejected. The owner was notified.')}>Reject</button>}
              {m.status === 'PUBLISHED' && <button className="btn btn-sm btn-outline-dark" disabled={st.busy || !reason} onClick={() => run(() => api(`/api/admin/businesses/${id}/suspend`, { method: 'POST', body: { reason } }), 'Suspended (hidden from the directory).')}>Suspend</button>}
            </div>
          </div>
          <div className="info-block">
            <h3 className="h6 fw-bold">Owner outreach</h3>
            {card.phone && <a className="btn btn-sm btn-outline-sun mb-2" href={telHref(card.phone)}><i className="bi bi-telephone me-1" />{card.phone}</a>}
            <div className="small mb-2">Status: <b>{label(m.outreachStatus)}</b>{m.lastContactedAt && ` · last contact ${fmtDate(m.lastContactedAt)}`}</div>
            {m.outreachNote && <pre className="small bg-light p-2 rounded" style={{ whiteSpace: 'pre-wrap' }}>{m.outreachNote}</pre>}
            <OutreachForm value={outreach} setValue={setOutreach} busy={st.busy}
              onSave={() => run(() => api(`/api/admin/businesses/${id}/outreach`, { method: 'POST', body: outreach }), 'Outreach logged.').then(() => setOutreach(o => ({ ...o, note: '' })))} />
          </div>
        </div>
      )}
    </div>
  );
}

function OutreachForm({ value, setValue, onSave, busy }) {
  return (
    <div className="d-flex flex-column gap-2">
      <select className="form-select form-select-sm" aria-label="Outreach status" value={value.status} onChange={e => setValue(v => ({ ...v, status: e.target.value }))}>
        {OUTREACH.map(o => <option key={o} value={o}>{label(o)}</option>)}
      </select>
      <input className="form-control form-control-sm" placeholder="Note (who you spoke to, next step)" value={value.note} onChange={e => setValue(v => ({ ...v, note: e.target.value }))} aria-label="Outreach note" />
      <button className="btn btn-sm btn-dark" disabled={busy} onClick={onSave}>Log call / email</button>
    </div>
  );
}

function Outreach() {
  const [status, setStatus] = useQueryState('status', 'NOT_CONTACTED');
  const [state, setState] = useQueryState('state', '');
  const [page, setPage] = useQueryState('page', '0');
  const list = useLoad(() => api('/api/admin/businesses/outreach', { query: { status, state, page } }), [status, state, page]);
  const [draft, setDraft] = useState({});
  const log = async id => {
    const v = draft[id] || { status: 'CONTACTED', note: '' };
    try { await api(`/api/admin/businesses/${id}/outreach`, { method: 'POST', body: v }); setDraft(d => ({ ...d, [id]: undefined })); list.reload(); }
    catch (e) { alert(errorText(e)); }
  };
  return (
    <div className="info-block">
      <h2 className="h5 fw-bold">Call list: listings to confirm with owners</h2>
      <p className="small text-muted-2">Businesses we listed from public sources. Call or email the owner to confirm details and invite them to claim the listing (a good way to start a relationship).</p>
      <div className="row g-2 mb-3">
        <div className="col-md-4"><select className="form-select form-select-sm" aria-label="Outreach status" value={status} onChange={e => setStatus(e.target.value)}>{OUTREACH.map(o => <option key={o} value={o}>{label(o)}</option>)}</select></div>
        <div className="col-md-2"><select className="form-select form-select-sm" aria-label="State" value={state} onChange={e => setState(e.target.value)}><option value="">All states</option>{STATE_CODES.map(c => <option key={c}>{c}</option>)}</select></div>
      </div>
      {list.loading ? <Spinner /> : <ErrorBox error={list.error} />}
      {list.data?.content.map(m => {
        const c = m.detail.card, v = draft[c.id] || { status: m.outreachStatus === 'NOT_CONTACTED' ? 'CONTACTED' : m.outreachStatus, note: '' };
        return (
          <div className="biz-row flex-wrap" key={c.id}>
            <div className="flex-grow-1" style={{ minWidth: 220 }}>
              <Link to={`/admin/businesses/${c.id}`} className="fw-semibold">{c.name}</Link>
              <div className="small text-muted-2">{c.category} · {c.city}, {c.state}{m.lastContactedAt && ` · last contact ${fmtDate(m.lastContactedAt)}`}</div>
              <div className="small">{c.phone && <a href={telHref(c.phone)} className="me-3"><i className="bi bi-telephone" /> {c.phone}</a>}{safeUrl(c.website) && <a href={safeUrl(c.website)} target="_blank" rel="noopener noreferrer"><i className="bi bi-globe2" /> website</a>}</div>
            </div>
            <select className="form-select form-select-sm" style={{ width: 180 }} aria-label="New status" value={v.status} onChange={e => setDraft(d => ({ ...d, [c.id]: { ...v, status: e.target.value } }))}>{OUTREACH.map(o => <option key={o} value={o}>{label(o)}</option>)}</select>
            <input className="form-control form-control-sm" style={{ width: 220 }} placeholder="Note" aria-label="Note" value={v.note} onChange={e => setDraft(d => ({ ...d, [c.id]: { ...v, note: e.target.value } }))} />
            <button className="btn btn-sm btn-dark" onClick={() => log(c.id)}>Log</button>
          </div>
        );
      })}
      {list.data && pageTotal(list.data) === 0 && <Empty title="No listings with this status" icon="bi-telephone" />}
      <Pager page={list.data} onPage={n => setPage(String(n))} />
    </div>
  );
}

function Import() {
  const [file, setFile] = useState(null);
  const [result, setResult] = useState(null);
  const [st, setSt] = useState({ busy: false, error: null, dry: true });
  const run = async dryRun => {
    const form = new FormData(); form.append('file', file);
    setSt({ busy: true, error: null, dry: dryRun });
    try { setResult(await api(`/api/admin/businesses/import?dryRun=${dryRun}`, { method: 'POST', form })); setSt({ busy: false, error: null, dry: dryRun }); }
    catch (error) { setSt({ busy: false, error, dry: dryRun }); }
  };
  return (
    <div className="info-block" style={{ maxWidth: 820 }}>
      <h2 className="h5 fw-bold">Bulk import from CSV</h2>
      <p className="small text-muted-2">Columns: <code>name, category, city, state, source_url</code> (required) plus optional <code>subtitle, description, address, area, phone, website, women_owned (yes/no), minority_owned, tags (separated by ;), source_name</code>. Use <code>docs/bulk-import-template.csv</code>. Always run the check first; duplicates (same name, city and state) are skipped.</p>
      <input type="file" accept=".csv,text/csv" className="form-control mb-2" onChange={e => { setFile(e.target.files[0] || null); setResult(null); }} aria-label="CSV file" />
      <div className="d-flex gap-2">
        <button className="btn btn-outline-sun" disabled={!file || st.busy} onClick={() => run(true)}>Check file</button>
        <button className="btn btn-sun" disabled={!file || st.busy || !result || !st.dry || result.errors.length > 0} onClick={() => run(false)}>Import now</button>
      </div>
      <ErrorBox error={st.error} />
      {result && (
        <div className={`alert mt-3 ${result.errors.length ? 'alert-warning' : 'alert-success'}`}>
          <div><b>{st.dry ? 'Check result' : 'Imported'}:</b> {result.imported} new{st.dry ? ' ready to import' : ''}, {result.updated ?? 0} existing listings {st.dry ? 'to fill in' : 'filled in'}, {result.skippedDuplicates} already complete, {result.errors.length} rows with problems.</div>
          {result.errors.length > 0 && <ul className="small mb-0 mt-2">{result.errors.slice(0, 50).map(e => <li key={e.row}>Row {e.row}: {e.message}</li>)}</ul>}
        </div>
      )}
    </div>
  );
}

function Requests() {
  const [status, setStatus] = useQueryState('status', 'OPEN');
  const [type, setType] = useQueryState('type', '');
  const [page, setPage] = useQueryState('page', '0');
  const list = useLoad(() => api('/api/admin/requests', { query: { status: status === 'ALL' ? '' : status, type, page } }), [status, type, page]);
  const rows = list.data?.content || [];
  return (
    <div className="info-block">
      <h2 className="h5 fw-bold">Requests</h2>
      <div className="row g-2 mb-3">
        <div className="col-md-3"><select className="form-select form-select-sm" aria-label="Status" value={status} onChange={e => setStatus(e.target.value)}>
          {['OPEN', 'SUBMITTED', 'IN_PROGRESS', 'NEEDS_INFO', 'COMPLETED', 'CANCELLED', 'ALL'].map(s => <option key={s} value={s === 'ALL' ? 'ALL' : s}>{s === 'OPEN' ? 'All open' : label(s)}</option>)}</select></div>
        <div className="col-md-3"><select className="form-select form-select-sm" aria-label="Type" value={type} onChange={e => setType(e.target.value)}>
          <option value="">All types</option>{['LISTING_REVIEW', 'UPDATE_REQUEST', 'WEBSITE_BUILD', 'PLAN_CHANGE', 'CLAIM', 'GENERAL'].map(t => <option key={t} value={t}>{label(t)}</option>)}</select></div>
      </div>
      {list.loading ? <Spinner /> : <ErrorBox error={list.error} />}
      {list.data && (rows.length === 0 ? <Empty title="No requests" icon="bi-inbox" /> : (
        <div className="table-responsive"><table className="table table-sm align-middle">
          <thead><tr><th>Number</th><th>Request</th><th>From</th><th>Status</th><th>Updated</th></tr></thead>
          <tbody>{rows.map(r => (
            <tr key={r.id} className="clickable" onClick={() => navigate(`/admin/requests/${r.id}`)}>
              <td className="font-monospace">{r.number}</td><td><Link to={`/admin/requests/${r.id}`}>{r.title}</Link><div className="small text-muted-2">{label(r.type)}</div></td>
              <td className="small">{r.contactName}<div className="text-muted-2">{r.contactEmail}</div></td><td><StatusBadge status={r.status} /></td><td className="small">{fmtDateTime(r.updatedAt)}</td>
            </tr>))}</tbody>
        </table></div>
      ))}
      <Pager page={list.data} onPage={n => setPage(String(n))} />
    </div>
  );
}

function RequestAdmin({ id }) {
  const r = useLoad(() => api(`/api/admin/requests/${id}`), [id]);
  const [status, setStatus] = useState({ status: 'IN_PROGRESS', note: '' });
  const [done, setDone] = useState({ note: '', link: '' });
  const [err, setErr] = useState(null);
  const act = async fn => { setErr(null); try { r.setData(await fn()); } catch (e) { setErr(e); } };
  if (r.loading) return <Spinner />;
  if (r.error) return <ErrorBox error={r.error} />;
  const x = r.data;
  const closed = ['COMPLETED', 'CANCELLED'].includes(x.status);
  return (
    <div className="row g-4">
      <div className="col-xl-8"><div className="info-block">
        <Link to="/admin/requests" className="small">← Requests</Link>
        <div className="mt-2"><RequestThread request={x} allowLink replyLabel="Send to owner"
          onReply={async (body, link) => r.setData(await api(`/api/admin/requests/${id}/messages`, { method: 'POST', body: { body, link } }))} /></div>
      </div></div>
      <div className="col-xl-4">
        <div className="info-block mb-3">
          <h3 className="h6 fw-bold">Contact</h3>
          <div className="small">{x.contactName}<br /><a href={`mailto:${x.contactEmail}`}>{x.contactEmail}</a></div>
          {x.subjectId && ['LISTING_REVIEW', 'UPDATE_REQUEST', 'CLAIM'].includes(x.type) && <Link className="btn btn-sm btn-light mt-2" to={`/admin/businesses/${x.subjectId}`}>Open the business</Link>}
        </div>
        {!closed && (
          <>
            <div className="info-block mb-3">
              <h3 className="h6 fw-bold">Change status</h3>
              <select className="form-select form-select-sm mb-2" aria-label="Status" value={status.status} onChange={e => setStatus(s => ({ ...s, status: e.target.value }))}>
                {['IN_PROGRESS', 'NEEDS_INFO', 'CANCELLED'].map(s => <option key={s} value={s}>{label(s)}</option>)}</select>
              <input className="form-control form-control-sm mb-2" placeholder="Note to the owner (optional)" value={status.note} onChange={e => setStatus(s => ({ ...s, note: e.target.value }))} aria-label="Note" />
              <button className="btn btn-sm btn-dark" onClick={() => act(() => api(`/api/admin/requests/${id}/status`, { method: 'PUT', body: status }))}>Update status</button>
            </div>
            <div className="info-block">
              <h3 className="h6 fw-bold">Mark as completed</h3>
              <p className="small text-muted-2">The owner sees "Completed" with this link in their portal and gets an email.{x.type === 'PLAN_CHANGE' && ' Completing a plan change switches their plan.'}{x.type === 'CLAIM' && ' Completing a claim gives them the listing.'}</p>
              <input className="form-control form-control-sm mb-2" type="url" placeholder="Link to the result (live page, website…)" value={done.link} onChange={e => setDone(d => ({ ...d, link: e.target.value }))} aria-label="Result link" />
              <textarea className="form-control form-control-sm mb-2" rows={2} placeholder="Note (optional)" value={done.note} onChange={e => setDone(d => ({ ...d, note: e.target.value }))} aria-label="Completion note" />
              <button className="btn btn-sm btn-success" onClick={() => act(() => api(`/api/admin/requests/${id}/complete`, { method: 'POST', body: { note: done.note || null, link: done.link || null } }))}>Mark completed</button>
            </div>
          </>
        )}
        <ErrorBox error={err} />
      </div>
    </div>
  );
}

function Owners() {
  const [q, setQ] = useQueryState('q', '');
  const [page, setPage] = useQueryState('page', '0');
  const [text, setText] = useState(q);
  const list = useLoad(() => api('/api/admin/owners', { query: { q, page } }), [q, page]);
  const setPlan = async (o, plan) => { try { await api(`/api/admin/owners/${o.id}/plan`, { method: 'PUT', body: { plan } }); list.reload(); } catch (e) { alert(errorText(e)); } };
  return (
    <div className="info-block">
      <h2 className="h5 fw-bold">Owners &amp; plans</h2>
      <form className="input-group input-group-sm mb-3" style={{ maxWidth: 420 }} onSubmit={e => { e.preventDefault(); setQ(text); }}>
        <input className="form-control" placeholder="Search name or email" value={text} onChange={e => setText(e.target.value)} aria-label="Search owners" /><button className="btn btn-outline-secondary">Search</button>
      </form>
      {list.loading ? <Spinner /> : <ErrorBox error={list.error} />}
      {list.data && (
        <div className="table-responsive"><table className="table table-sm align-middle">
          <thead><tr><th>Name</th><th>Contact</th><th>Verified</th><th>Plan</th><th>Joined</th></tr></thead>
          <tbody>{list.data.content.map(o => (
            <tr key={o.id}>
              <td>{o.fullName}{o.role === 'ADMIN' && <span className="badge text-bg-dark ms-1">Admin</span>}</td>
              <td className="small"><a href={`mailto:${o.email}`}>{o.email}</a><br />{o.phone}</td>
              <td className="small">{o.emailVerified ? '✓ email' : '✗ email'} · {o.phoneVerified ? '✓ phone' : <span title="Phone codes are off for now. Call this number to confirm it before approving the listing.">✗ phone · <b>call to confirm</b></span>}</td>
              <td><select className="form-select form-select-sm" aria-label={`Plan for ${o.fullName}`} value={o.plan} onChange={e => setPlan(o, e.target.value)}>
                {['FREE', 'VERIFIED', 'FEATURED', 'FEATURED_PRO'].map(p => <option key={p} value={p}>{label(p)}</option>)}</select></td>
              <td className="small">{fmtDate(o.createdAt)}</td>
            </tr>))}</tbody>
        </table></div>
      )}
      <Pager page={list.data} onPage={n => setPage(String(n))} />
    </div>
  );
}

function Reviews() {
  const list = useLoad(() => api('/api/admin/reviews'), []);
  const hide = async (r, hidden) => { await api(`/api/admin/reviews/${r.id}`, { method: 'PUT', body: { hidden } }).catch(e => alert(errorText(e))); list.reload(); };
  return (
    <div className="info-block">
      <h2 className="h5 fw-bold">Recent ratings</h2>
      <p className="small text-muted-2">One rating per device per business, max 20 a day per network (IP addresses are stored only as hashes). Hide ratings that look like spam.</p>
      {list.loading ? <Spinner /> : <ErrorBox error={list.error} />}
      {list.data?.length === 0 && <Empty title="No ratings yet" icon="bi-star" />}
      {list.data?.length > 0 && (
        <table className="table table-sm align-middle"><thead><tr><th>Business</th><th>Stars</th><th>When</th><th /></tr></thead>
          <tbody>{list.data.map(r => (
            <tr key={r.id} className={r.hidden ? 'opacity-50' : ''}>
              <td><Link to={`/admin/businesses/${r.businessId}`}>Open</Link></td><td>{'★'.repeat(r.stars)}{'☆'.repeat(5 - r.stars)}</td>
              <td className="small">{fmtDateTime(r.createdAt)}</td>
              <td><button className="btn btn-sm btn-light" onClick={() => hide(r, !r.hidden)}>{r.hidden ? 'Show' : 'Hide'}</button></td>
            </tr>))}</tbody></table>
      )}
    </div>
  );
}

// ---------------- Our own forms (saved in Postgres): Contact messages and Website leads ----------------
const MSG_STATUSES = ['NEW', 'CONTACTED', 'IN_PROGRESS', 'WAITING_ON_CUSTOMER', 'DONE', 'CLOSED'];
const LEAD_STATUSES = ['NEW', 'CONTACTED', 'QUOTE_SENT', 'DEPOSIT_PAID', 'IN_PROGRESS', 'WAITING_ON_CUSTOMER', 'COMPLETED', 'CANCELLED'];
const CONTACT_WAYS = [{ value: '', label: '—' }, { value: 'EMAIL', label: 'Email' }, { value: 'CALL', label: 'Phone call' }, { value: 'TEXT', label: 'Text message' }];
const STATE_OPTIONS = [{ value: '', label: '—' }, ...STATE_CODES.map(c => ({ value: c, label: c }))];

function FormStatus({ status }) {
  const tone = { NEW: 'bg-danger', CONTACTED: 'bg-info text-dark', QUOTE_SENT: 'bg-info text-dark', DEPOSIT_PAID: 'bg-success', IN_PROGRESS: 'bg-primary',
    WAITING_ON_CUSTOMER: 'bg-warning text-dark', DONE: 'bg-secondary', COMPLETED: 'bg-secondary', CLOSED: 'bg-light text-dark border', CANCELLED: 'bg-light text-dark border' }[status] || 'bg-light text-dark';
  return <span className={`badge ${tone}`}>{label(status)}</span>;
}

/** Shared list screen: status filter, search, table, paging. */
function FormList({ title, endpoint, statuses, base, columns, intro }) {
  const [status, setStatus] = useQueryState('status', 'OPEN');
  const [q, setQ] = useQueryState('q', '');
  const [page, setPage] = useQueryState('page', '0');
  const [text, setText] = useState(q);
  const list = useLoad(() => api(endpoint, { query: { status: status === 'ALL' ? '' : status, q, page } }), [status, q, page]);
  const rows = list.data?.content || [];
  return (
    <div className="info-block">
      <h2 className="h5 fw-bold">{title}</h2>
      {intro && <p className="small text-muted-2">{intro}</p>}
      <div className="row g-2 mb-3">
        <div className="col-md-3"><select className="form-select form-select-sm" aria-label="Status" value={status} onChange={e => setStatus(e.target.value)}>
          {['OPEN', ...statuses, 'ALL'].map(st => <option key={st} value={st}>{st === 'OPEN' ? 'All open' : st === 'ALL' ? 'Everything' : label(st)}</option>)}</select></div>
        <form className="col-md-5" role="search" onSubmit={e => { e.preventDefault(); setQ(text.trim()); }}>
          <input className="form-control form-control-sm" type="search" placeholder="Search name, email or business" aria-label="Search" value={text} onChange={e => setText(e.target.value)} />
        </form>
      </div>
      {list.loading ? <Spinner /> : <ErrorBox error={list.error} onRetry={list.reload} />}
      {list.data && (rows.length === 0 ? <Empty title="Nothing here" icon="bi-inbox" /> : (
        <div className="table-responsive"><table className="table table-sm align-middle">
          <thead><tr>{columns.map(([h]) => <th key={h}>{h}</th>)}<th>Status</th><th>Received</th></tr></thead>
          <tbody>{rows.map(r => (
            <tr key={r.id} className="clickable" onClick={() => navigate(`${base}/${r.id}`)}>
              {columns.map(([h, cell], i) => <td key={h}>{i === 0 ? <Link to={`${base}/${r.id}`}>{cell(r)}</Link> : cell(r)}</td>)}
              <td><FormStatus status={r.status} /></td><td className="small text-nowrap">{fmtDateTime(r.createdAt)}</td>
            </tr>))}</tbody>
        </table></div>
      ))}
      <Pager page={list.data} onPage={n => setPage(String(n))} />
    </div>
  );
}

/** Shared detail screen: status + private notes + every field the person typed, all editable. */
function FormEditor({ endpoint, back, backLabel, statuses, toForm, toDetails, fields, header }) {
  const item = useLoad(() => api(endpoint), [endpoint]);
  const [form, setForm] = useState(null);
  const [st, setSt] = useState({ busy: false, saved: false, error: null });
  useEffect(() => { if (item.data) setForm({ status: item.data.status, adminNotes: item.data.adminNotes || '', ...toForm(item.data) }); }, [item.data]);   // eslint-disable-line react-hooks/exhaustive-deps
  if (item.loading || (!form && !item.error)) return <Spinner />;
  if (item.error) return <ErrorBox error={item.error} onRetry={item.reload} />;
  const save = async e => {
    e.preventDefault(); setSt({ busy: true, saved: false, error: null });
    try {
      const r = await api(endpoint, { method: 'PUT', body: { status: form.status, adminNotes: form.adminNotes, details: toDetails(form) } });
      setForm({ status: r.status, adminNotes: r.adminNotes || '', ...toForm(r) }); setSt({ busy: false, saved: true, error: null });
    } catch (error) { setSt({ busy: false, saved: false, error }); }
  };
  const errors = st.error?.fieldErrors;
  const d = item.data;
  return (
    <form onSubmit={save}>
      <Link to={back} className="small"><i className="bi bi-arrow-left me-1" />{backLabel}</Link>
      <div className="info-block mt-2">
        <div className="d-flex flex-wrap justify-content-between gap-2 mb-3">
          <div>{header(d)}<div className="small text-muted-2">Received {fmtDateTime(d.createdAt)} · last updated {fmtDateTime(d.updatedAt)}</div></div>
          <div className="d-flex gap-2 align-items-start">
            {d.email && <a className="btn btn-light btn-sm" href={`mailto:${d.email}`}><i className="bi bi-envelope me-1" />Email</a>}
            {d.phone && <a className="btn btn-light btn-sm" href={telHref(d.phone)}><i className="bi bi-telephone me-1" />Call</a>}
          </div>
        </div>
        <div className="row g-3">
          <Field label="Status" name="status" as="select" options={statuses.map(x => ({ value: x, label: label(x) }))} form={form} setForm={setForm} col="col-md-4" />
          <Field label="Team notes (only admins see these)" name="adminNotes" as="textarea" maxLength={5000} form={form} setForm={setForm} col="col-md-8" />
        </div>
      </div>
      <div className="info-block mt-3">
        <h3 className="h6 fw-bold mb-3">What they sent (you can correct it)</h3>
        <div className="row g-3">{fields.map(f => <Field key={f.name} form={form} setForm={setForm} errors={errors} {...f} />)}</div>
      </div>
      <div className="d-flex align-items-center gap-3 mt-3">
        <button className="btn btn-sun" disabled={st.busy}>{st.busy ? 'Saving…' : 'Save changes'}</button>
        {st.saved && <span className="small text-success"><i className="bi bi-check-circle me-1" />Saved</span>}
      </div>
      {st.error && <div className="mt-2"><ErrorBox error={st.error} /></div>}
    </form>
  );
}

const MSG_KEYS = ['topic', 'name', 'business', 'businessType', 'city', 'state', 'businessWebsite', 'email', 'phone', 'preferredContact', 'bestTime', 'budget', 'timeline', 'message'];
const pick = (o, keys) => Object.fromEntries(keys.map(k => [k, o[k] ?? '']));
const orNull = o => Object.fromEntries(Object.entries(o).map(([k, v]) => [k, v === '' ? null : v]));

function Messages() {
  return (
    <FormList title="Contact messages" endpoint="/api/admin/contact-messages" statuses={MSG_STATUSES} base="/admin/messages"
      intro="Everything sent with the Contact form and the free AI Visibility Score form. Open one to update its status, add notes or correct details."
      columns={[['From', r => r.business || r.name], ['Topic', r => r.kind === 'SCORE' ? 'Free AI Visibility Score' : (r.topic || '—')],
        ['Contact', r => <span className="small">{r.name}<br /><span className="text-muted-2">{r.email}{r.phone && ` · ${r.phone}`}</span></span>]]} />
  );
}

function MessageAdmin({ id }) {
  return (
    <FormEditor endpoint={`/api/admin/contact-messages/${id}`} back="/admin/messages" backLabel="All messages" statuses={MSG_STATUSES}
      toForm={d => pick(d, MSG_KEYS)} toDetails={f => orNull(pick(f, MSG_KEYS))}
      header={d => <><div className="eyebrow">{d.kind === 'SCORE' ? 'Free AI Visibility Score' : 'Contact message'}</div><h2 className="h5 fw-bold mb-0">{d.business || d.name}</h2>
        {d.aboutBusinessId && <Link className="small" to={`/admin/businesses/${d.aboutBusinessId}`}>About this business page</Link>}</>}
      fields={[
        { label: 'Topic', name: 'topic', maxLength: 80, col: 'col-md-6' },
        { label: 'Name', name: 'name', required: true, maxLength: 120, col: 'col-md-6' },
        { label: 'Email', name: 'email', type: 'email', required: true, col: 'col-md-6' },
        { label: 'Phone', name: 'phone', type: 'tel', col: 'col-md-3' },
        { label: 'Contact by', name: 'preferredContact', as: 'select', options: CONTACT_WAYS, col: 'col-md-3' },
        { label: 'Business', name: 'business', maxLength: 140, col: 'col-md-6' },
        { label: 'Type of business', name: 'businessType', maxLength: 80, col: 'col-md-6' },
        { label: 'City', name: 'city', maxLength: 80, col: 'col-md-4' },
        { label: 'State', name: 'state', as: 'select', options: STATE_OPTIONS, col: 'col-md-2' },
        { label: 'Business website', name: 'businessWebsite', maxLength: 200, col: 'col-md-6' },
        { label: 'Best time', name: 'bestTime', maxLength: 80, col: 'col-md-4' },
        { label: 'Budget', name: 'budget', maxLength: 40, col: 'col-md-4' },
        { label: 'Timeline', name: 'timeline', maxLength: 40, col: 'col-md-4' },
        { label: 'Message', name: 'message', as: 'textarea', maxLength: 3000 },
      ]} />
  );
}

const LEAD_KEYS = ['packageCode', 'need', 'businessName', 'businessType', 'city', 'state', 'currentWebsite', 'pages', 'contactName', 'email', 'phone', 'preferredContact', 'timeline', 'notes'];

function WebsiteLeads() {
  return (
    <FormList title="Website leads" endpoint="/api/admin/website-requests" statuses={LEAD_STATUSES} base="/admin/website-requests"
      intro="Requests from the Website development page. Each one also becomes a numbered request under Requests. Mark Deposit paid once Stripe shows the payment."
      columns={[['Business', r => r.businessName], ['Package', r => r.packageName], ['Need', r => label(r.need)],
        ['Contact', r => <span className="small">{r.contactName}<br /><span className="text-muted-2">{r.email}{r.phone && ` · ${r.phone}`}</span></span>]]} />
  );
}

function WebsiteLeadAdmin({ id }) {
  const packages = useLoad(() => api('/api/webdev/packages'), []);
  const pkgOptions = (packages.data || []).map(p => ({ value: p.code, label: `${p.name} (${p.priceLabel})` }));
  return (
    <FormEditor endpoint={`/api/admin/website-requests/${id}`} back="/admin/website-requests" backLabel="All website leads" statuses={LEAD_STATUSES}
      toForm={d => ({ ...pick(d, LEAD_KEYS), pages: d.pages ?? '' })}
      toDetails={f => ({ ...orNull(pick(f, LEAD_KEYS)), pages: f.pages === '' || f.pages == null ? null : Number(f.pages) })}
      header={d => <><div className="eyebrow">Website lead · {d.packageName}</div><h2 className="h5 fw-bold mb-0">{d.businessName}</h2></>}
      fields={[
        { label: 'Package', name: 'packageCode', as: 'select', options: pkgOptions.length ? pkgOptions : [{ value: '', label: 'Loading…' }], col: 'col-md-6' },
        { label: 'Need', name: 'need', as: 'select', options: [{ value: 'NEW_WEBSITE', label: 'New website' }, { value: 'IMPROVE_WEBSITE', label: 'Improve website' }], col: 'col-md-6' },
        { label: 'Business name', name: 'businessName', required: true, maxLength: 140, col: 'col-md-6' },
        { label: 'Type of business', name: 'businessType', maxLength: 80, col: 'col-md-6' },
        { label: 'City', name: 'city', maxLength: 80, col: 'col-md-4' },
        { label: 'State', name: 'state', as: 'select', options: STATE_OPTIONS, col: 'col-md-2' },
        { label: 'Current website', name: 'currentWebsite', maxLength: 250, col: 'col-md-6' },
        { label: 'Pages', name: 'pages', type: 'number', min: 1, max: 200, col: 'col-md-3' },
        { label: 'Timeline', name: 'timeline', maxLength: 40, col: 'col-md-3' },
        { label: 'Contact by', name: 'preferredContact', as: 'select', options: CONTACT_WAYS, col: 'col-md-6' },
        { label: 'Contact name', name: 'contactName', required: true, maxLength: 120, col: 'col-md-6' },
        { label: 'Email', name: 'email', type: 'email', required: true, col: 'col-md-6' },
        { label: 'Phone', name: 'phone', type: 'tel', col: 'col-md-6' },
        { label: 'Notes from the customer', name: 'notes', as: 'textarea', maxLength: 3000 },
      ]} />
  );
}

function AiIndex() {
  const [st, setSt] = useState({ busy: false, msg: '', error: null });
  const run = async () => {
    setSt({ busy: true, msg: '', error: null });
    try { const r = await api('/api/admin/assistant/reindex', { method: 'POST' }); setSt({ busy: false, msg: `Re-indexed ${r?.indexed ?? 'all'} listings.`, error: null }); }
    catch (error) { setSt({ busy: false, msg: '', error }); }
  };
  return (
    <div className="info-block" style={{ maxWidth: 680 }}>
      <h2 className="h5 fw-bold">AI knowledge index (RAG)</h2>
      <p className="small text-muted-2">Published listings are added to the AI guide's vector index automatically when they change. Rebuild everything after a big CSV import or if answers look out of date.</p>
      <button className="btn btn-sun" disabled={st.busy} onClick={run}>{st.busy ? 'Rebuilding…' : 'Rebuild AI index'}</button>
      {st.msg && <div className="alert alert-success small mt-3 mb-0">{st.msg}</div>}
      <ErrorBox error={st.error} />
    </div>
  );
}

export default function Admin({ params }) {
  const { user, ready, isAdmin } = useAuth();
  useTitle('Admin');
  if (!ready) return <Spinner />;
  if (!user || !isAdmin) return <Redirect to="/admin/login" />;
  const { section = '', id } = params;
  const page = {
    '': <Dashboard />, alerts: <Alerts />, outreach: <Outreach />, import: <Import />, owners: <Owners />, reviews: <Reviews />,
    ai: <AiIndex />,
    messages: id ? <MessageAdmin id={id} /> : <Messages />,
    'website-requests': id ? <WebsiteLeadAdmin id={id} /> : <WebsiteLeads />,
    account: <div className="info-block" style={{ maxWidth: 620 }}><h2 className="h5 fw-bold">Change your password</h2>
      <p className="small text-muted-2">Signed in as {user.email}. Changing it signs you out on your other devices.</p><ChangePasswordForm /></div>,
    businesses: id ? <BusinessAdmin id={id} /> : <Businesses />,
    requests: id ? <RequestAdmin id={id} /> : <Requests />,
  }[section] ?? <Redirect to="/admin" />;
  return (
    <div className="admin-layout">
      <aside className="admin-side" aria-label="Admin sections">
        <div className="fw-bold px-2 mb-2"><i className="bi bi-shield-check text-sun me-1" />Admin</div>
        {SECTIONS.map(([s, l, i]) => <NavLink key={s} to={`/admin${s ? '/' + s : ''}`} exact={!s} className="side-link"><i className={`bi ${i}`} />{l}</NavLink>)}
      </aside>
      <div className="admin-main">
        <div className="d-flex justify-content-between align-items-center mb-3">
          <h1 className="h4 fw-bold mb-0">{SECTIONS.find(([s]) => s === section)?.[1] || 'Admin'}</h1>
          <div className="d-flex gap-2 align-items-center"><span className="small text-muted-2 d-none d-md-inline">{user.email}</span><AlertBell /></div>
        </div>
        {page}
      </div>
    </div>
  );
}
