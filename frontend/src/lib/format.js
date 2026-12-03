import { useEffect } from 'react';
export const fmtDate = d => d ? new Date(d).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' }) : '';
export const fmtDateTime = d => d ? new Date(d).toLocaleString(undefined, { month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' }) : '';
export const label = s => (s || '').toLowerCase().replace(/_/g, ' ').replace(/^\w/, c => c.toUpperCase());
export const telHref = p => 'tel:' + (p || '').replace(/[^0-9+]/g, '');
export const safeUrl = u => { try { const x = new URL(u); return x.protocol === 'https:' || x.protocol === 'http:' ? x.href : null; } catch { return null; } };
export const STATUS_BADGE = {
  SUBMITTED: 'text-bg-secondary', IN_PROGRESS: 'text-bg-primary', NEEDS_INFO: 'text-bg-warning', COMPLETED: 'text-bg-success', CANCELLED: 'text-bg-light',
  DRAFT: 'text-bg-light', PENDING_REVIEW: 'text-bg-warning', PUBLISHED: 'text-bg-success', REJECTED: 'text-bg-danger', SUSPENDED: 'text-bg-dark',
};
export function useTitle(t) { useEffect(() => { document.title = t ? `${t} · HelloBizUSA` : 'HelloBizUSA · Local businesses, verified'; }, [t]); }
