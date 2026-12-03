import React, { useEffect, useRef, useState } from 'react';
import { api, errorText, newId } from '../lib/api.js';
import { Link } from '../lib/router.jsx';
import { usePlace } from '../lib/place.jsx';
import { placeName } from '../data/states.js';
import { PERSONA } from '../lib/persona.js';
import { BotMsg, PersonaAvatar } from './BotMsg.jsx';
import { useBusinessModal } from './BusinessModal.jsx';

const KEY = 'hb.chat';
function conversationId() {
  let id = null;
  try { id = localStorage.getItem(KEY); } catch { /* ignore */ }
  if (!id) { id = newId(); try { localStorage.setItem(KEY, id); } catch { /* ignore */ } }
  return id;
}

/*
 * The AI guide. Answers come back as structured data (reply + recommended businesses + follow-up
 * questions) from Spring AI, grounded in our listings (RAG). The conversation id stays in this
 * browser so the guide remembers earlier messages (chat memory stored in Postgres).
 */
export function AssistantPanel({ height = 380 }) {
  const { open } = useBusinessModal();   // AI-found businesses open in the same details window as the cards
  const show = id => e => { if (e.metaKey || e.ctrlKey || e.shiftKey) return; e.preventDefault(); open(id); };
  const p = usePlace();
  const [id, setId] = useState(conversationId);
  const [msgs, setMsgs] = useState([]);
  const [input, setInput] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const body = useRef(null);

  useEffect(() => {
    api(`/api/chat/${id}/history`).then(h => setMsgs((h || []).map(m => ({ role: m.role === 'user' ? 'user' : 'bot', text: m.text })))).catch(() => {});
  }, [id]);
  useEffect(() => { body.current?.scrollTo({ top: body.current.scrollHeight, behavior: 'smooth' }); }, [msgs, busy]);

  const send = async text => {
    const message = (text ?? input).trim();
    if (!message || busy) return;
    setInput(''); setError('');
    setMsgs(m => [...m, { role: 'user', text: message }]);
    setBusy(true);
    try {
      const r = await api('/api/chat', { method: 'POST', body: { conversationId: id, message, state: p.state, city: p.city } });
      setMsgs(m => [...m, { role: 'bot', text: r.reply, recs: r.recommendations, followUps: r.followUps }]);
    } catch (e) { setError(errorText(e)); }
    finally { setBusy(false); }
  };

  const reset = async () => {
    try { await api(`/api/chat/${id}`, { method: 'DELETE' }); } catch { /* ignore */ }
    const fresh = newId();
    try { localStorage.setItem(KEY, fresh); } catch { /* ignore */ }
    setMsgs([]); setId(fresh);
  };

  const last = msgs[msgs.length - 1];
  const where = placeName(p.state, p.city);
  const starters = [`Best tacos in ${where}?`, `Women-owned cafés in ${where}`, 'Ethiopian or Eritrean restaurants near me', 'Find an online business coach'];

  return (
    <div className="card assistant">
      <div className="head d-flex align-items-center gap-2">
        <PersonaAvatar />
        <div className="flex-grow-1"><div className="fw-bold">{PERSONA.name} <span className="fw-normal opacity-75">· Local business guide</span></div><div className="small opacity-75">Recommends only real businesses from our directory</div></div>
        {msgs.length > 0 && <button className="btn btn-sm btn-outline-light" onClick={reset} title="Start a new conversation">New chat</button>}
      </div>
      <div className="chat-body" ref={body} style={{ height }} aria-live="polite">
        {msgs.length === 0 && (
          <BotMsg>Hi! This is {PERSONA.name}. I can help you find local businesses in {where}. What are you looking for?</BotMsg>
        )}
        {msgs.map((m, i) => {
          const inner = (
            <>
              <div style={{ whiteSpace: 'pre-wrap' }}>{m.text}</div>
              {m.recs?.map(r => (
                <Link key={r.id} to={`/business/${r.id}`} className="mini" onClick={show(r.id)}>
                  <div className="fw-semibold">{r.name}</div>
                  <div className="small text-muted-2">{r.category} · {r.city}, {r.state}</div>
                  {r.why && <div className="small">{r.why}</div>}
                </Link>
              ))}
            </>
          );
          return m.role === 'bot' ? <BotMsg key={i}>{inner}</BotMsg> : <div key={i} className={`msg ${m.role}`}>{inner}</div>;
        })}
        {busy && <BotMsg typing />}
        {error && <div className="alert alert-warning small">{error}</div>}
      </div>
      <div className="p-2 border-top bg-white">
        <div className="d-flex flex-wrap gap-1 mb-2">
          {(last?.role === 'bot' && last.followUps?.length ? last.followUps : msgs.length === 0 ? starters : []).slice(0, 4).map(s => (
            <button key={s} className="cat-chip small" onClick={() => send(s)} disabled={busy}>{s}</button>
          ))}
        </div>
        <form className="input-group" onSubmit={e => { e.preventDefault(); send(); }}>
          <input className="form-control" maxLength={800} placeholder="Ask about any business, food, service…" aria-label="Message the AI guide"
            value={input} onChange={e => setInput(e.target.value)} />
          <button className="btn btn-sun" disabled={busy || !input.trim()} aria-label="Send"><i className="bi bi-send-fill" /></button>
        </form>
      </div>
    </div>
  );
}

/** Floating "Ask AI" button available on every public page. */
export function ChatWidget() {
  const [open, setOpen] = useState(false);
  return (
    <>
      {open && <div className="chat-pop"><AssistantPanel height={340} /></div>}
      <button className="btn btn-sun chat-fab shadow" onClick={() => setOpen(o => !o)} aria-expanded={open} aria-label={open ? 'Close AI guide' : 'Open AI guide'}>
        <i className={`bi ${open ? 'bi-x-lg' : 'bi-stars'} me-1`} />{open ? 'Close' : 'Ask AI'}
      </button>
    </>
  );
}
