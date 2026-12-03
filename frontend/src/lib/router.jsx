import React, { createContext, useContext, useEffect, useMemo, useState } from 'react';

/*
 * Tiny History-API router (about 60 lines) so the app has no routing dependency.
 * Routes are matched in order; ":name" segments become params, a trailing "?" makes one optional.
 */
const RouterCtx = createContext(null);

export function navigate(to, { replace = false } = {}) {
  if (to === window.location.pathname + window.location.search) return;
  window.history[replace ? 'replaceState' : 'pushState']({}, '', to);
  window.dispatchEvent(new PopStateEvent('popstate'));
  window.scrollTo({ top: 0, behavior: 'instant' in window ? 'instant' : 'auto' });
}

export function RouterProvider({ children }) {
  const [loc, setLoc] = useState({ path: window.location.pathname, search: window.location.search });
  useEffect(() => {
    const on = () => setLoc({ path: window.location.pathname, search: window.location.search });
    window.addEventListener('popstate', on);
    return () => window.removeEventListener('popstate', on);
  }, []);
  const value = useMemo(() => ({ ...loc, query: new URLSearchParams(loc.search) }), [loc]);
  return <RouterCtx.Provider value={value}>{children}</RouterCtx.Provider>;
}

export const useLocation = () => useContext(RouterCtx);

export function matchPath(pattern, path) {
  const p = pattern.split('/').filter(Boolean), s = path.split('/').filter(Boolean);
  const params = {};
  for (let i = 0; i < Math.max(p.length, s.length); i++) {
    const seg = p[i];
    if (seg === undefined) return null;
    const optional = seg.endsWith('?');
    const name = optional ? seg.slice(1, -1) : seg.slice(1);
    if (seg.startsWith(':')) {
      if (s[i] === undefined) { if (optional) continue; return null; }
      params[name] = decodeURIComponent(s[i]);
    } else if (seg !== s[i]) return null;
  }
  return params;
}

/** <Routes routes={[['/', Home], ['/business/:id', Business]]} fallback={NotFound} /> */
export function Routes({ routes, fallback: Fallback }) {
  const { path } = useLocation();
  for (const [pattern, Component] of routes) {
    const params = matchPath(pattern, path);
    if (params) return <Component params={params} />;
  }
  return Fallback ? <Fallback /> : null;
}

export function Link({ to, children, onClick, ...rest }) {
  return (
    <a href={to} {...rest} onClick={e => {
      onClick?.(e);
      if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || rest.target) return;
      e.preventDefault();
      navigate(to);
    }}>{children}</a>
  );
}

export function NavLink({ to, className = '', activeClass = 'active', exact = false, ...rest }) {
  const { path, search } = useLocation();
  const [toPath, toSearch] = to.split('?');
  const active = exact ? path === toPath && (!toSearch || search === '?' + toSearch) : path === toPath || path.startsWith(toPath + '/');
  return <Link to={to} className={`${className} ${active ? activeClass : ''}`.trim()} {...rest} />;
}

export function Redirect({ to }) {
  useEffect(() => { navigate(to, { replace: true }); }, [to]);
  return null;
}
