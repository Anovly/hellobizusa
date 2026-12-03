import React, { useState } from 'react';
import { ErrorBox, Field } from '../components/Common.jsx';
import { api } from '../lib/api.js';
import { useAuth } from '../lib/auth.jsx';
import { useLocation } from '../lib/router.jsx';
import { usePlace } from '../lib/place.jsx';
import { STATE_CODES, STATES } from '../data/states.js';
import { useTitle } from '../lib/format.js';

export const TOPICS = ['Website development', 'Directory listing or claiming a listing', 'Plans & pricing', 'AI marketing services',
  'Fix something on a listing', 'Partnership', 'Something else'];
const CONTACT_WAYS = [{ value: 'EMAIL', label: 'Email' }, { value: 'CALL', label: 'Phone call' }, { value: 'TEXT', label: 'Text message' }];
const BEST_TIMES = ['', 'Weekday mornings', 'Weekday afternoons', 'Weekday evenings', 'Weekends', 'Any time'];
const BUDGETS = ['', 'Under $1,000', '$1,000 – $1,500', '$1,500 – $3,000', '$3,000+', 'Not sure yet'];
const TIMELINES = ['', 'As soon as possible', 'Within a month', '1–3 months', 'Just exploring'];

/**
 * The only way to reach us from the site (no email address or phone number is shown).
 * Collects what the team needs before contacting the person back.
 * kind=SCORE is the "Request your free AI Visibility Score" version.
 */
export function ContactForm({ kind = 'CONTACT', about, presetTopic = '', presetMessage = '' }) {
  const { user } = useAuth();
  const p = usePlace();
  const score = kind === 'SCORE';
  const [form, setForm] = useState({
    topic: presetTopic || (score ? '' : ''), name: user?.fullName || '', business: '', businessType: '', city: p.city || '', state: p.state || '',
    businessWebsite: '', email: user?.email || '', phone: user?.phone || '', preferredContact: 'EMAIL', bestTime: '', budget: '', timeline: '',
    message: presetMessage, website: '',
  });
  const [state, setState] = useState({ busy: false, done: false, error: null });
  const needsPhone = score || form.preferredContact !== 'EMAIL';
  const isWebsite = form.topic === 'Website development';
  const submit = async e => {
    e.preventDefault(); setState({ busy: true, done: false, error: null });
    try { await api('/api/contact', { method: 'POST', body: { ...form, kind, about: about || null } }); setState({ busy: false, done: true, error: null }); }
    catch (err) { setState({ busy: false, done: false, error: err }); }
  };
  if (state.done) return (
    <div className="alert alert-success mb-0"><i className="bi bi-check-circle me-1" />
      {score ? "Thanks! We'll send your free AI Visibility Score within 2 business days." : "Thank you! We received your message and will contact you within one business day"}
      {!score && <> by {form.preferredContact === 'EMAIL' ? 'email' : form.preferredContact === 'CALL' ? 'phone' : 'text message'}</>}.
    </div>
  );
  const errors = state.error?.fieldErrors;
  const F = props => <Field form={form} setForm={setForm} errors={errors} {...props} />;
  return (
    <form className="row g-3" onSubmit={submit}>
      {!score && F({ label: 'What can we help with?', name: 'topic', as: 'select', required: true, options: [{ value: '', label: 'Choose a topic' }, ...TOPICS.map(t => ({ value: t, label: t }))] })}

      <div className="col-12"><h3 className="h6 fw-bold mb-0 mt-1">About you</h3></div>
      {F({ label: 'Your name', name: 'name', required: true, maxLength: 120, autoComplete: 'name', col: 'col-md-6' })}
      {F({ label: 'Email', name: 'email', type: 'email', required: true, autoComplete: 'email', col: 'col-md-6' })}
      {F({ label: needsPhone ? 'Phone' : 'Phone (optional)', name: 'phone', type: 'tel', required: needsPhone, autoComplete: 'tel', col: 'col-md-6' })}
      {F({ label: 'Contact me by', name: 'preferredContact', as: 'select', options: CONTACT_WAYS, col: 'col-md-3' })}
      {F({ label: 'Best time', name: 'bestTime', as: 'select', options: BEST_TIMES.map(t => ({ value: t, label: t || 'Any' })), col: 'col-md-3' })}

      <div className="col-12"><h3 className="h6 fw-bold mb-0 mt-1">About your business</h3></div>
      {F({ label: score ? 'Business name' : 'Business name (if you have one)', name: 'business', required: score, maxLength: 140, col: 'col-md-6' })}
      {F({ label: 'Type of business', name: 'businessType', maxLength: 80, placeholder: 'Restaurant, salon, contractor, coach…', col: 'col-md-6' })}
      {F({ label: 'City', name: 'city', maxLength: 80, col: 'col-md-4' })}
      {F({ label: 'State', name: 'state', as: 'select', options: [{ value: '', label: '—' }, ...STATE_CODES.map(c => ({ value: c, label: STATES[c].name }))], col: 'col-md-3' })}
      {F({ label: score ? 'Website or Google listing' : 'Current website (if any)', name: 'businessWebsite', maxLength: 200, placeholder: 'yourbusiness.com', col: 'col-md-5' })}
      {isWebsite && F({ label: 'Budget', name: 'budget', as: 'select', options: BUDGETS.map(t => ({ value: t, label: t || 'Choose' })), col: 'col-md-6' })}
      {isWebsite && F({ label: 'When do you need it?', name: 'timeline', as: 'select', options: TIMELINES.map(t => ({ value: t, label: t || 'Choose' })), col: 'col-md-6' })}

      {F({ label: score ? 'Anything we should know? (optional)' : 'How can we help?', name: 'message', as: 'textarea', required: !score, maxLength: 3000,
        placeholder: score ? '' : 'Tell us what you need, your goals and any questions. The more details, the faster we can help.' })}
      <div className="visually-hidden" aria-hidden="true"><label>Leave empty<input tabIndex={-1} autoComplete="off" value={form.website} onChange={e => setForm(f => ({ ...f, website: e.target.value }))} /></label></div>
      <div className="col-12"><button className="btn btn-sun" disabled={state.busy}>{state.busy ? 'Sending…' : score ? 'Request my free score' : 'Send'}</button></div>
      {state.error && <div className="col-12"><ErrorBox error={state.error} /></div>}
    </form>
  );
}

export default function Contact() {
  useTitle('Contact us');
  const { query } = useLocation();
  const about = query.get('about');
  const topic = query.get('topic');
  const presetTopic = about ? 'Fix something on a listing' : topic ? (/website/i.test(topic) ? 'Website development' : /visibility|growth|marketing/i.test(topic) ? 'AI marketing services' : 'Plans & pricing') : '';
  return (
    <div className="container py-5">
      <div className="row g-5">
        <div className="col-lg-4">
          <div className="eyebrow">Contact us</div>
          <h1 className="section-title">Tell us how we can help</h1>
          <p className="small text-muted-2">Business owners with an account: send requests from your portal to get a request number and follow every update there.</p>
        </div>
        <div className="col-lg-8">
          <div className="info-block">
            <ContactForm about={about} presetTopic={presetTopic} presetMessage={about ? 'Something on this business page needs fixing: ' : topic ? `I'm interested in: ${topic}. ` : ''} />
          </div>
        </div>
      </div>
    </div>
  );
}
