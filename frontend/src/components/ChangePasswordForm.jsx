import React, { useState } from 'react';
import { ErrorBox, Field } from './Common.jsx';
import { api, tokenStore } from '../lib/api.js';
import { useAuth } from '../lib/auth.jsx';
import { useStepUp } from '../lib/stepup.jsx';

/** Change password while signed in. Owners also confirm email + phone codes. Other devices get signed out. */
export default function ChangePasswordForm() {
  const { setUser } = useAuth();
  const { verified } = useStepUp();
  const [form, setForm] = useState({ currentPassword: '', newPassword: '', confirm: '' });
  const [state, setState] = useState({ busy: false, error: null, done: false });
  const submit = async e => {
    e.preventDefault();
    if (form.newPassword !== form.confirm) { setState({ busy: false, done: false, error: 'The two new passwords do not match.' }); return; }
    setState({ busy: true, error: null, done: false });
    try {
      const session = await verified(() => api('/api/auth/password/change', { method: 'POST', body: { currentPassword: form.currentPassword, newPassword: form.newPassword } }));
      tokenStore.set(session.token); setUser(session.owner);
      setForm({ currentPassword: '', newPassword: '', confirm: '' });
      setState({ busy: false, error: null, done: true });
    } catch (err) { setState({ busy: false, done: false, error: err.cancelled ? null : err }); }
  };
  return (
    <form className="row g-3" onSubmit={submit}>
      <Field label="Current password" name="currentPassword" type="password" required autoComplete="current-password" form={form} setForm={setForm} />
      <Field label="New password" name="newPassword" type="password" required minLength={8} maxLength={72} autoComplete="new-password" help="At least 8 characters." form={form} setForm={setForm} errors={state.error?.fieldErrors} col="col-md-6" />
      <Field label="Repeat new password" name="confirm" type="password" required autoComplete="new-password" form={form} setForm={setForm} col="col-md-6" />
      <div className="col-12"><button className="btn btn-sun" disabled={state.busy}>{state.busy ? 'Saving…' : 'Change password'}</button></div>
      {state.done && <div className="col-12"><div className="alert alert-success small mb-0">Password changed. You stay signed in here; other devices were signed out. We emailed you a notice.</div></div>}
      {state.error && <div className="col-12"><ErrorBox error={state.error} /></div>}
    </form>
  );
}
