import React, { createContext, useCallback, useContext, useRef, useState } from 'react';
import { api, errorText } from './api.js';
import { useAuth } from './auth.jsx';
import { usePhoneCodes } from './authSettings.js';

/*
 * Step-up verification. Before an owner uploads, submits or sends a request, the server
 * requires fresh codes from BOTH their email and phone (403 VERIFY_REQUIRED).
 * Wrap the action:  await verified(() => api(...))  -> opens the code screen if needed, then retries.
 * Codes are always checked on the server, never in the browser.
 */
const StepUpCtx = createContext(null);

export function StepUpProvider({ children }) {
  const { user, refresh } = useAuth();
  const phoneCodes = usePhoneCodes();
  const [open, setOpen] = useState(false);
  const [sent, setSent] = useState(false);
  const [codes, setCodes] = useState({ emailCode: '', phoneCode: '' });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const pending = useRef(null);

  const send = async () => {
    setBusy(true); setError('');
    try { await api('/api/auth/verify/send-both', { method: 'POST' }); setSent(true); }
    catch (e) { setError(errorText(e)); }
    finally { setBusy(false); }
  };

  const ask = () => new Promise((resolve, reject) => {
    pending.current = { resolve, reject };
    setCodes({ emailCode: '', phoneCode: '' }); setError(''); setSent(false); setOpen(true);
  });

  const verified = useCallback(async action => {
    try { return await action(); }
    catch (e) {
      if (!e?.verifyRequired) throw e;
      await ask();
      return action();
    }
  }, []);

  const confirm = async ev => {
    ev.preventDefault();
    setBusy(true); setError('');
    try {
      await api('/api/auth/verify/confirm-both', { method: 'POST', body: codes });
      await refresh();
      setOpen(false);
      pending.current?.resolve();
    } catch (e) { setError(errorText(e)); }
    finally { setBusy(false); }
  };

  const cancel = () => { setOpen(false); pending.current?.reject(Object.assign(new Error('Verification cancelled'), { cancelled: true })); };

  return (
    <StepUpCtx.Provider value={{ verified, verifyNow: ask }}>
      {children}
      {open && (
        <div className="hb-modal" role="dialog" aria-modal="true" aria-labelledby="stepup-title">
          <form className="hb-modal-card" onSubmit={confirm}>
            <h2 id="stepup-title" className="h5 fw-bold"><i className="bi bi-shield-lock me-2 text-sun" />Confirm it's you</h2>
            <p className="small text-muted-2 mb-3">
              {phoneCodes
                ? <>For your security we send a 6-digit code to <b>{user?.email}</b> and to <b>{user?.phone}</b>. Enter both to continue.</>
                : <>For your security we send a 6-digit code to <b>{user?.email}</b>. Enter it to continue.</>}
              {' '}You won't be asked again for 30 minutes.
            </p>
            {!sent ? (
              <button type="button" className="btn btn-sun w-100" onClick={send} disabled={busy}>
                {busy ? 'Sending…' : phoneCodes ? 'Send my codes' : 'Send my code'}
              </button>
            ) : (
              <>
                <div className="row g-2">
                  <div className={phoneCodes ? 'col-6' : 'col-12'}>
                    <label className="form-label small fw-semibold" htmlFor="su-email">Email code</label>
                    <input id="su-email" className="form-control code-in" inputMode="numeric" maxLength={6} autoComplete="one-time-code" required
                      value={codes.emailCode} onChange={e => setCodes(c => ({ ...c, emailCode: e.target.value.replace(/\D/g, '') }))} />
                  </div>
                  {phoneCodes && (
                    <div className="col-6">
                      <label className="form-label small fw-semibold" htmlFor="su-phone">Phone code</label>
                      <input id="su-phone" className="form-control code-in" inputMode="numeric" maxLength={6} required
                        value={codes.phoneCode} onChange={e => setCodes(c => ({ ...c, phoneCode: e.target.value.replace(/\D/g, '') }))} />
                    </div>
                  )}
                </div>
                <button className="btn btn-sun w-100 mt-3" disabled={busy || codes.emailCode.length !== 6 || (phoneCodes && codes.phoneCode.length !== 6)}>
                  {busy ? 'Checking…' : 'Verify and continue'}
                </button>
                <button type="button" className="btn btn-link btn-sm w-100" onClick={send} disabled={busy}>{phoneCodes ? 'Send new codes' : 'Send a new code'}</button>
              </>
            )}
            {error && <div className="alert alert-danger small mt-3 mb-0">{error}</div>}
            <button type="button" className="btn btn-light w-100 mt-2" onClick={cancel}>Cancel</button>
          </form>
        </div>
      )}
    </StepUpCtx.Provider>
  );
}

export const useStepUp = () => useContext(StepUpCtx);
