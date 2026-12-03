import { API_BASE } from '../config.js';

const TOKEN_KEY = 'hb.token';
const DEVICE_KEY = 'hb.device';

function store() { try { return window.localStorage; } catch { return null; } }
export const tokenStore = {
  get: () => store()?.getItem(TOKEN_KEY) || null,
  set: t => { try { t ? store()?.setItem(TOKEN_KEY, t) : store()?.removeItem(TOKEN_KEY); } catch { /* private mode */ } },
};

function randomId() {
  return (globalThis.crypto?.randomUUID?.() || (Date.now().toString(36) + Math.random().toString(36).slice(2) + Math.random().toString(36).slice(2)));
}

/** Random id kept in this browser: lets one device give one rating per business, and keeps chat memory. */
export function deviceId() {
  let id = null;
  try { id = store()?.getItem(DEVICE_KEY); } catch { /* ignore */ }
  if (!id) { id = randomId(); try { store()?.setItem(DEVICE_KEY, id); } catch { /* ignore */ } }
  return id;
}

export function newId() { return randomId(); }

export class ApiError extends Error {
  constructor(status, message, body) {
    super(message);
    this.status = status;
    this.body = body;
  }
  /** True when the server wants fresh email + phone codes before this action. */
  get verifyRequired() { return this.status === 403 && (this.body?.detail === 'VERIFY_REQUIRED' || this.message === 'VERIFY_REQUIRED'); }
  get fieldErrors() { return this.body?.fields || null; }
}

let onUnauthorized = () => {};
export function setUnauthorizedHandler(fn) { onUnauthorized = fn; }

/**
 * fetch wrapper: JSON in/out, JWT, device id and readable errors (Spring ProblemDetail).
 * If a saved token has expired, a public call is retried once without it.
 */
export async function api(path, { method = 'GET', body, form, query, auth = true, signal } = {}) {
  let url = API_BASE + path;
  if (query) {
    const qs = new URLSearchParams(Object.entries(query).filter(([, v]) => v !== undefined && v !== null && v !== ''));
    const s = qs.toString();
    if (s) url += (url.includes('?') ? '&' : '?') + s;
  }
  const send = async withToken => {
    const headers = { 'X-Device-Id': deviceId() };
    const token = withToken ? tokenStore.get() : null;
    if (token) headers.Authorization = 'Bearer ' + token;
    let payload;
    if (form) payload = form;
    else if (body !== undefined) { headers['Content-Type'] = 'application/json'; payload = JSON.stringify(body); }
    return { res: await fetch(url, { method, headers, body: payload, signal }), usedToken: !!token };
  };

  let { res, usedToken } = await send(auth);
  if (res.status === 401 && usedToken) {
    const protectedPath = /^\/api\/(owner|admin)\//.test(path) || /^\/api\/auth\/(me|verify)/.test(path);
    tokenStore.set(null);
    onUnauthorized();
    if (!protectedPath) ({ res } = await send(false));
  }
  if (res.status === 204) return null;
  const text = await res.text();
  let data = null;
  if (text) { try { data = JSON.parse(text); } catch { data = { detail: text }; } }
  if (!res.ok) {
    const msg = data?.detail || data?.message || data?.title || (res.status === 413 ? 'That file is too large.' : `Request failed (${res.status})`);
    throw new ApiError(res.status, msg, data);
  }
  return data;
}

export const errorText = e => {
  if (!e) return '';
  if (e.fieldErrors && typeof e.fieldErrors === 'object') {
    const list = Array.isArray(e.fieldErrors) ? e.fieldErrors.map(f => f.message || f.defaultMessage || f)
      : Object.entries(e.fieldErrors).map(([k, v]) => `${k}: ${v}`);
    if (list.length) return list.join(' · ');
  }
  if (e.status === 0 || e.name === 'TypeError') return 'Cannot reach the server. Please check your connection and try again.';
  return e.message || 'Something went wrong.';
};
