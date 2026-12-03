import React, { useState } from 'react';
import { FEATURE_INFO } from '../lib/featureInfo.js';

/** Small (i) button: shows an explanation on hover, keyboard focus or tap. */
export function InfoTip({ text, label }) {
  const [open, setOpen] = useState(false);
  return (
    <span className="info-tip" onMouseEnter={() => setOpen(true)} onMouseLeave={() => setOpen(false)}>
      <button type="button" className="info-i" aria-label={`About ${label}`} aria-expanded={open}
        onClick={() => setOpen(o => !o)} onFocus={() => setOpen(true)} onBlur={() => setOpen(false)}>
        <i className="bi bi-info-circle" aria-hidden="true" />
      </button>
      {open && <span className="info-pop" role="tooltip">{text}</span>}
    </span>
  );
}

/** A feature line on a pricing card, with its (i) when we have an explanation. */
export function FeatureItem({ f }) {
  return <li><i className="bi bi-check2" />{f}{FEATURE_INFO[f] && <InfoTip text={FEATURE_INFO[f]} label={f} />}</li>;
}
