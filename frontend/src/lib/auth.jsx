import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { api, setUnauthorizedHandler, tokenStore } from './api.js';

const AuthCtx = createContext(null);

/** Owner / admin session: JWT in localStorage, profile from /api/auth/me. */
export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [ready, setReady] = useState(false);

  const refresh = useCallback(async () => {
    if (!tokenStore.get()) { setUser(null); setReady(true); return null; }
    try { const me = await api('/api/auth/me'); setUser(me); return me; }
    catch { setUser(null); return null; }
    finally { setReady(true); }
  }, []);

  useEffect(() => { setUnauthorizedHandler(() => setUser(null)); refresh(); }, [refresh]);

  const accept = session => { tokenStore.set(session.token); setUser(session.owner); return session.owner; };
  const value = {
    user, ready, refresh, setUser,
    isAdmin: user?.role === 'ADMIN',
    login: (email, password) => api('/api/auth/login', { method: 'POST', body: { email, password }, auth: false }).then(accept),
    adminLogin: (email, password) => api('/api/auth/admin/login', { method: 'POST', body: { email, password }, auth: false }).then(accept),
    register: form => api('/api/auth/register', { method: 'POST', body: form, auth: false }).then(accept),
    logout: () => { tokenStore.set(null); setUser(null); },
  };
  return <AuthCtx.Provider value={value}>{children}</AuthCtx.Provider>;
}

export const useAuth = () => useContext(AuthCtx);
