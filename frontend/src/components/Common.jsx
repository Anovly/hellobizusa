import React from 'react';
import { errorText } from '../lib/api.js';

export const Spinner = ({ text = 'Loading…' }) => (
  <div className="d-flex align-items-center gap-2 text-muted-2 py-4 justify-content-center" role="status">
    <span className="spinner-border spinner-border-sm" aria-hidden="true" /> {text}
  </div>
);

export const ErrorBox = ({ error, onRetry }) => error ? (
  <div className="alert alert-danger d-flex align-items-center gap-2" role="alert">
    <i className="bi bi-exclamation-triangle" /> <span className="flex-grow-1">{typeof error === 'string' ? error : errorText(error)}</span>
    {onRetry && <button className="btn btn-sm btn-outline-danger" onClick={onRetry}>Try again</button>}
  </div>
) : null;

export const Empty = ({ icon = 'bi-search', title, children }) => (
  <div className="text-center py-5 text-muted-2">
    <i className={`bi ${icon} fs-1 d-block mb-2 text-sun`} />
    <div className="fw-semibold text-body">{title}</div>
    {children && <div className="small mt-1">{children}</div>}
  </div>
);

export function Pager({ page, onPage }) {
  if (!page || page.totalPages <= 1) return null;
  const n = page.number ?? page.page?.number ?? 0, total = page.totalPages ?? page.page?.totalPages ?? 1;
  return (
    <nav className="d-flex justify-content-center align-items-center gap-2 my-4" aria-label="Pages">
      <button className="btn btn-sm btn-outline-sun" disabled={n === 0} onClick={() => onPage(n - 1)}>Previous</button>
      <span className="small text-muted-2">Page {n + 1} of {total}</span>
      <button className="btn btn-sm btn-outline-sun" disabled={n + 1 >= total} onClick={() => onPage(n + 1)}>Next</button>
    </nav>
  );
}

/** Labeled input bound to form[name]; shows a field error from the API if any. */
export function Field({ label, name, form, setForm, errors, type = 'text', as, options, help, required, col = 'col-12', ...rest }) {
  const id = 'f-' + name;
  const value = form[name] ?? (type === 'checkbox' ? false : '');
  const onChange = e => setForm(f => ({ ...f, [name]: type === 'checkbox' ? e.target.checked : e.target.value }));
  const err = errors?.[name];
  if (type === 'checkbox') {
    return (
      <div className={col}>
        <div className="form-check">
          <input id={id} type="checkbox" className="form-check-input" checked={!!value} onChange={onChange} {...rest} />
          <label htmlFor={id} className="form-check-label">{label}</label>
        </div>
      </div>
    );
  }
  const cls = `form-${as === 'select' ? 'select' : 'control'} ${err ? 'is-invalid' : ''}`;
  return (
    <div className={col}>
      <label htmlFor={id} className="form-label small fw-semibold">{label}{required && <span className="text-danger"> *</span>}</label>
      {as === 'select' ? (
        <select id={id} className={cls} value={value} onChange={onChange} required={required} {...rest}>
          {options.map(o => typeof o === 'string' ? <option key={o} value={o}>{o || '—'}</option> : <option key={o.value} value={o.value}>{o.label}</option>)}
        </select>
      ) : as === 'textarea' ? (
        <textarea id={id} className={cls} value={value} onChange={onChange} required={required} rows={4} {...rest} />
      ) : (
        <input id={id} type={type} className={cls} value={value} onChange={onChange} required={required} {...rest} />
      )}
      {err ? <div className="invalid-feedback">{err}</div> : help && <div className="form-text">{help}</div>}
    </div>
  );
}

/** Small hook for "load this JSON, show spinner/error, let me reload". */
export function useLoad(fn, deps) {
  const [state, setState] = React.useState({ data: null, error: null, loading: true });
  const reload = React.useCallback(() => {
    let alive = true;
    setState(s => ({ ...s, loading: true, error: null }));
    Promise.resolve().then(fn).then(data => alive && setState({ data, error: null, loading: false }))
      .catch(error => alive && setState({ data: null, error, loading: false }));
    return () => { alive = false; };
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);
  React.useEffect(() => reload(), [reload]);
  return { ...state, reload, setData: data => setState(s => ({ ...s, data })) };
}

export const pageTotal = p => p?.totalElements ?? p?.page?.totalElements ?? 0;
