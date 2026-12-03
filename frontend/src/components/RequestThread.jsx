import React, { useState } from 'react';
import { ErrorBox } from './Common.jsx';
import { fmtDateTime, label, safeUrl, STATUS_BADGE } from '../lib/format.js';

export const StatusBadge = ({ status }) => <span className={`badge ${STATUS_BADGE[status] || 'text-bg-light'}`}>{label(status)}</span>;

/** Conversation for one request (owner portal and admin portal share it). */
export default function RequestThread({ request: r, onReply, canReply = true, replyLabel = 'Send reply', allowLink = false }) {
  const [body, setBody] = useState('');
  const [link, setLink] = useState('');
  const [state, setState] = useState({ busy: false, error: null });
  const done = safeUrl(r.completionLink);
  const send = async e => {
    e.preventDefault(); setState({ busy: true, error: null });
    try { await onReply(body, link || null); setBody(''); setLink(''); setState({ busy: false, error: null }); }
    catch (err) { setState({ busy: false, error: err.cancelled ? null : err }); }
  };
  return (
    <div>
      <div className="d-flex flex-wrap align-items-center gap-2 mb-1">
        <span className="font-monospace fw-bold">{r.number}</span><StatusBadge status={r.status} /><span className="small text-muted-2">{label(r.type)}</span>
      </div>
      <h2 className="h5 fw-bold">{r.title}</h2>
      {r.status === 'COMPLETED' && (
        <div className="alert alert-success d-flex align-items-center gap-2">
          <i className="bi bi-check-circle-fill fs-5" />
          <div className="flex-grow-1">Completed{r.completedAt ? ` ${fmtDateTime(r.completedAt)}` : ''}.</div>
          {done && <a className="btn btn-sm btn-success" href={done} target="_blank" rel="noopener noreferrer">Open the result <i className="bi bi-box-arrow-up-right" /></a>}
        </div>
      )}
      <div className="thread">
        {r.messages.map(m => (
          <div key={m.id} className={`thread-msg ${m.author.toLowerCase()}`}>
            <div className="small text-muted-2 mb-1"><b>{m.author === 'OWNER' ? (m.authorName || 'Owner') : m.author === 'SYSTEM' ? 'HelloBizUSA' : (m.authorName || 'HelloBizUSA team')}</b> · {fmtDateTime(m.createdAt)}</div>
            <div style={{ whiteSpace: 'pre-wrap' }}>{m.body}</div>
            {safeUrl(m.link) && <a className="small" href={safeUrl(m.link)} target="_blank" rel="noopener noreferrer"><i className="bi bi-link-45deg" />{m.link}</a>}
          </div>
        ))}
      </div>
      {canReply && r.status !== 'CANCELLED' && (
        <form onSubmit={send} className="mt-3">
          <label htmlFor="reply" className="form-label small fw-semibold">Reply</label>
          <textarea id="reply" className="form-control mb-2" rows={3} maxLength={4000} required value={body} onChange={e => setBody(e.target.value)} />
          {allowLink && <input className="form-control form-control-sm mb-2" type="url" placeholder="Optional link (https://…)" value={link} onChange={e => setLink(e.target.value)} aria-label="Optional link" />}
          <button className="btn btn-sun btn-sm" disabled={state.busy}>{state.busy ? 'Sending…' : replyLabel}</button>
        </form>
      )}
      <ErrorBox error={state.error} />
    </div>
  );
}
