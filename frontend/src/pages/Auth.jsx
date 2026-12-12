import React, { useState } from 'react';
import { ErrorBox, Field } from '../components/Common.jsx';
import { useAuth } from '../lib/auth.jsx';
import { Link, navigate, useLocation } from '../lib/router.jsx';
import { useTitle } from '../lib/format.js';
import { usePhoneCodes } from '../lib/authSettings.js';
import { api } from '../lib/api.js';

function AuthCard({ title, subtitle, children }) {
  return (
    <div className="container py-5" style={{ maxWidth: 520 }}>
      <div className="tool-card card p-4">
        <h1 className="h3 fw-bold">{title}</h1>
        {subtitle && <p className="small text-muted-2">{subtitle}</p>}
        {children}
      </div>
    </div>
  );
}

function afterLogin(query, fallback) {
  const next = query.get('next');
  return next && next.startsWith('/') && !next.startsWith('//') ? next : fallback;
}

export function Login() {
  useTitle('Sign in');
  const { login } = useAuth();
  const { query } = useLocation();
  const [form, setForm] = useState({ email: '', password: '' });
  const [state, setState] = useState({ busy: false, error: null });
  const submit = async e => {
    e.preventDefault(); setState({ busy: true, error: null });
    try { const u = await login(form.email, form.password); navigate(afterLogin(query, u.role === 'ADMIN' ? '/admin' : '/portal'), { replace: true }); }
    catch (err) { setState({ busy: false, error: err }); }
  };
  return (
    <AuthCard title="Business owner sign in" subtitle="Manage your listing, photos, coupons, plan and requests.">
      <form className="row g-3" onSubmit={submit}>
        <Field label="Email" name="email" type="email" required autoComplete="email" form={form} setForm={setForm} />
        <Field label="Password" name="password" type="password" required autoComplete="current-password" form={form} setForm={setForm} />
        <div className="col-12"><button className="btn btn-sun w-100" disabled={state.busy}>{state.busy ? 'Signing in…' : 'Sign in'}</button></div>
        {state.error && <div className="col-12"><ErrorBox error={state.error.status === 401 ? 'Wrong email or password.' : state.error} /></div>}
      </form>
      <p className="small mt-3 mb-0"><Link to="/forgot-password">Forgot password?</Link> · New here? <Link to="/register">Create a free account</Link></p>
    </AuthCard>
  );
}

export function Register() {
  useTitle('Create account');
  const { register } = useAuth();
  const { query } = useLocation();
  const phoneCodes = usePhoneCodes();
  const [form, setForm] = useState({ fullName: '', email: '', phone: '', password: '' });
  const [state, setState] = useState({ busy: false, error: null });
  const claim = query.get('claim');
  const plan = query.get('plan');
  const submit = async e => {
    e.preventDefault(); setState({ busy: true, error: null });
    try {
      await register(form);
      navigate(claim ? `/business/${claim}` : plan ? `/portal/plan?plan=${plan}` : '/portal?welcome=1', { replace: true });
    } catch (err) { setState({ busy: false, error: err }); }
  };
  const errors = state.error?.fieldErrors;
  return (
    <AuthCard title="Create your owner account" subtitle={phoneCodes ? "Free. We'll send a code to your email and phone to confirm it's really you." : "Free. We'll send a code to your email to confirm it's really you."}>
      <form className="row g-3" onSubmit={submit}>
        <Field label="Full name" name="fullName" required autoComplete="name" form={form} setForm={setForm} errors={errors} />
        <Field label="Email" name="email" type="email" required autoComplete="email" form={form} setForm={setForm} errors={errors} />
        <Field label="Mobile phone" name="phone" type="tel" required autoComplete="tel" placeholder="(602) 555-0100" form={form} setForm={setForm} errors={errors} />
        <Field label="Password" name="password" type="password" required minLength={8} autoComplete="new-password" help="At least 8 characters." form={form} setForm={setForm} errors={errors} />
        <div className="col-12"><button className="btn btn-sun w-100" disabled={state.busy}>{state.busy ? 'Creating…' : 'Create account'}</button></div>
        {state.error && <div className="col-12"><ErrorBox error={state.error} /></div>}
      </form>
      <p className="small mt-3 mb-0">Already have an account? <Link to={claim ? `/login?next=${encodeURIComponent(`/business/${claim}#claim`)}` : plan ? `/login?next=${encodeURIComponent(`/portal/plan?plan=${plan}`)}` : '/login'}>Sign in</Link></p>
    </AuthCard>
  );
}

export function AdminLogin() {
  useTitle('Team sign in');
  const { adminLogin } = useAuth();
  const [form, setForm] = useState({ email: '', password: '' });
  const [state, setState] = useState({ busy: false, error: null });
  const submit = async e => {
    e.preventDefault(); setState({ busy: true, error: null });
    try { await adminLogin(form.email, form.password); navigate('/admin', { replace: true }); }
    catch (err) { setState({ busy: false, error: err }); }
  };
  return (
    <AuthCard title="HelloBizUSA team sign in" subtitle="For the admin team only.">
      <form className="row g-3" onSubmit={submit}>
        <Field label="Email" name="email" type="email" required autoComplete="username" form={form} setForm={setForm} />
        <Field label="Password" name="password" type="password" required autoComplete="current-password" form={form} setForm={setForm} />
        <div className="col-12"><button className="btn btn-dark w-100" disabled={state.busy}>{state.busy ? 'Signing in…' : 'Sign in'}</button></div>
        {state.error && <div className="col-12"><ErrorBox error={[401, 403].includes(state.error.status) ? 'Wrong email or password, or this account is not an admin.' : state.error} /></div>}
      </form>
      <p className="small mt-3 mb-0"><Link to="/forgot-password">Forgot password?</Link></p>
    </AuthCard>
  );
}

/** Forgot password: email -> codes to email (and phone) -> new password. */
export function ForgotPassword() {
  useTitle('Reset password');
  const [step, setStep] = useState('email');
  const phoneCodes = usePhoneCodes();
  const [form, setForm] = useState({ email: '', emailCode: '', phoneCode: '', newPassword: '', confirm: '' });
  const [state, setState] = useState({ busy: false, error: null });
  const digits = k => v => setForm(f => ({ ...f, [k]: v.replace(/\D/g, '').slice(0, 6) }));
  const sendCodes = async e => {
    e?.preventDefault(); setState({ busy: true, error: null });
    try { await api('/api/auth/password/forgot', { method: 'POST', body: { email: form.email }, auth: false }); setStep('codes'); setState({ busy: false, error: null }); }
    catch (err) { setState({ busy: false, error: err }); }
  };
  const reset = async e => {
    e.preventDefault();
    if (form.newPassword !== form.confirm) { setState({ busy: false, error: 'The two new passwords do not match.' }); return; }
    setState({ busy: true, error: null });
    try {
      await api('/api/auth/password/reset', { method: 'POST', auth: false,
        body: { email: form.email, emailCode: form.emailCode, phoneCode: form.phoneCode, newPassword: form.newPassword } });
      setStep('done'); setState({ busy: false, error: null });
    } catch (err) { setState({ busy: false, error: err }); }
  };
  if (step === 'done') return (
    <AuthCard title="Password reset">
      <div className="alert alert-success">Your new password is set and you were signed out on all devices.</div>
      <Link to="/login" className="btn btn-sun w-100">Sign in</Link>
      <p className="small text-muted-2 mt-2 mb-0">Team members: sign in at <Link to="/admin/login">the team sign-in page</Link>.</p>
    </AuthCard>
  );
  return (
    <AuthCard title="Reset your password" subtitle={step === 'email' ? (phoneCodes ? "Enter your account email. We'll send a 6-digit code to your email and to your phone." : "Enter your account email. We'll send a 6-digit code to your email.") : `If ${form.email} has an account, we sent ${phoneCodes ? 'the codes' : 'a code'}. They expire in 10 minutes.`}>
      {step === 'email' ? (
        <form className="row g-3" onSubmit={sendCodes}>
          <Field label="Email" name="email" type="email" required autoComplete="email" form={form} setForm={setForm} />
          <div className="col-12"><button className="btn btn-sun w-100" disabled={state.busy}>{state.busy ? 'Sending…' : 'Send my codes'}</button></div>
        </form>
      ) : (
        <form className="row g-3" onSubmit={reset}>
          <div className={phoneCodes ? 'col-6' : 'col-12'}><label className="form-label small fw-semibold" htmlFor="rp-email">Email code</label>
            <input id="rp-email" className="form-control code-in" inputMode="numeric" autoComplete="one-time-code" required value={form.emailCode} onChange={e => digits('emailCode')(e.target.value)} /></div>
          {phoneCodes && <>
            <div className="col-6"><label className="form-label small fw-semibold" htmlFor="rp-phone">Phone code</label>
              <input id="rp-phone" className="form-control code-in" inputMode="numeric" value={form.phoneCode} onChange={e => digits('phoneCode')(e.target.value)} /></div>
            <div className="col-12 small text-muted-2 mt-1">Owner accounts need both codes. Team accounts without a phone only need the email code.</div>
          </>}
          <Field label="New password" name="newPassword" type="password" required minLength={8} maxLength={72} autoComplete="new-password" help="At least 8 characters." form={form} setForm={setForm} errors={state.error?.fieldErrors} />
          <Field label="Repeat new password" name="confirm" type="password" required autoComplete="new-password" form={form} setForm={setForm} />
          <div className="col-12"><button className="btn btn-sun w-100" disabled={state.busy || form.emailCode.length !== 6}>{state.busy ? 'Saving…' : 'Set new password'}</button></div>
          <div className="col-12 text-center"><button type="button" className="btn btn-link btn-sm" onClick={sendCodes} disabled={state.busy}>Send new codes</button></div>
        </form>
      )}
      {state.error && <div className="mt-3"><ErrorBox error={state.error} /></div>}
      <p className="small mt-3 mb-0"><Link to="/login">Back to sign in</Link></p>
    </AuthCard>
  );
}

export function NotFound() {
  useTitle('Page not found');
  return <div className="container py-5 text-center"><h1 className="fw-bold">Page not found</h1><p><Link to="/">Go to the home page</Link></p></div>;
}
