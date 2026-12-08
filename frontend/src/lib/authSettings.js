import { useEffect, useState } from 'react';
import { api } from './api.js';

/*
 * Asks the server once whether phone codes are on (PHONE_CODES_ENABLED on the backend).
 * While SMS isn't set up they are off: only the email code is asked for, and the team
 * confirms the phone number with a call before approving a listing.
 */
let cached = null;
let loading = null;

export function usePhoneCodes() {
  const [on, setOn] = useState(cached ?? true);
  useEffect(() => {
    if (cached !== null) { setOn(cached); return; }
    loading ??= api('/api/auth/settings', { auth: false })
      .then(s => (cached = s?.phoneCodes !== false))
      .catch(() => { loading = null; return true; });
    let live = true;
    loading.then(v => { if (live) setOn(v); });
    return () => { live = false; };
  }, []);
  return on;
}
