import React, { useEffect, useRef } from 'react';
import { ContactForm } from '../pages/Contact.jsx';

/** "Report a problem" opens the usual contact form in a window (same form as the Contact page). */
export function ReportProblem({ b, onClose }) {
  const closeBtn = useRef(null);
  useEffect(() => {
    const onKey = e => { if (e.key === 'Escape') { e.stopPropagation(); onClose(); } };
    document.addEventListener('keydown', onKey, true);
    const overflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    closeBtn.current?.focus();
    return () => { document.removeEventListener('keydown', onKey, true); document.body.style.overflow = overflow; };
  }, [onClose]);

  return (
    <div className="m-back m-top" onMouseDown={e => e.target === e.currentTarget && onClose()}>
      <div className="form-window" role="dialog" aria-modal="true" aria-labelledby="r-title">
        <button ref={closeBtn} className="w-x" aria-label="Close" onClick={onClose}><i className="bi bi-x-lg" /></button>
        <div className="eyebrow">Report a problem</div>
        <h2 id="r-title" className="h4 fw-bold mb-3">{b.name}</h2>
        <ContactForm about={b.id} presetTopic="Fix something on a listing" presetMessage="Something on this business page needs fixing: " />
      </div>
    </div>
  );
}
