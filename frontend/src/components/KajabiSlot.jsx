import React, { useEffect, useRef, useState } from 'react';

/*
 * Space for a Kajabi form. Paste your Kajabi embed script URL (Kajabi > Marketing > Forms > Embed)
 * into VITE_KAJABI_CONTACT_EMBED. The slot stays hidden until the form actually renders,
 * and the fallback (our own form or a link) shows instead.
 */
// Accepts the script URL, or the whole <script src="…"></script> tag pasted from Kajabi.
export function kajabiSrc(value) {
  const v = (value || '').trim();
  const m = v.match(/src=["']([^"']+)["']/i);
  const url = m ? m[1] : v;
  try { const u = new URL(url); return u.protocol === 'https:' ? u.href : ''; } catch { return ''; }
}

export default function KajabiSlot({ embedSrc: raw, children }) {
  const embedSrc = kajabiSrc(raw);
  const ref = useRef(null);
  const [rendered, setRendered] = useState(false);
  useEffect(() => {
    const box = ref.current;
    if (!embedSrc || !box) return;
    // Add the script only once, even when React runs this effect twice (dev mode / StrictMode).
    if (!box.querySelector('script[data-kajabi]')) {
      const s = document.createElement('script');
      s.src = embedSrc; s.async = true; s.dataset.kajabi = '1';
      box.appendChild(s);
    }
    if (box.querySelector('form, iframe')) { setRendered(true); return; }
    const obs = new MutationObserver(() => {
      if (box.querySelector('form, iframe')) { setRendered(true); obs.disconnect(); }
    });
    obs.observe(box, { childList: true, subtree: true });
    return () => obs.disconnect();
  }, [embedSrc]);
  return (
    <>
      <div ref={ref} className={`kajabi-slot ${rendered ? 'has-form' : ''}`} aria-live="polite" />
      {!rendered && children}
    </>
  );
}
