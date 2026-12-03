import React from 'react';
import { usePlace } from '../lib/place.jsx';
import { skyline, RIDGES } from '../lib/skyline.js';
import { photoUrl, PHOTO_CAPTIONS, placeName, flagUrl } from '../data/states.js';

/** Sunset hero in the state's colours: real photo for the 6 featured states, drawn skyline elsewhere. */
export default function Hero({ title, eyebrow, children, compact, plain, decor, light }) {
  const p = usePlace();
  const photo = photoUrl(p.state);
  return (
    light ? (
      <section className="hero-light">
        <div className="container position-relative">
          {decor}
          {eyebrow && <div className="hero-light-eyebrow">{eyebrow}</div>}
          {title && <h1>{title}</h1>}
          {children}
        </div>
      </section>
    ) : (
    <section className={`hero ${compact ? 'compact' : ''}`}>
      {photo && <div className="sky-photo on" style={{ backgroundImage: `url(${photo})` }} aria-hidden="true" />}
      {photo && <span className="sky-caption"><i className="bi bi-camera me-1" />{PHOTO_CAPTIONS[p.state]}</span>}
      {!photo && <svg className="skyline" viewBox="0 0 1440 260" preserveAspectRatio="xMidYMax slice" aria-hidden="true" dangerouslySetInnerHTML={{ __html: skyline(p.state) }} />}
      <svg className="mountains" viewBox="0 0 1440 110" preserveAspectRatio="none" aria-hidden="true">
        <path style={{ fill: 'var(--page-bg)' }} d={RIDGES[p.info.ridge] || RIDGES.mountains} />
      </svg>
      <div className="container position-relative" style={{ zIndex: 3 }}>
        {decor}
        {plain ? (
          <div className="hero-crumb"><img src={flagUrl(p.state)} alt="" />Hello <b>{placeName(p.state, p.city)}</b><span className="opacity-75"> · {eyebrow}</span></div>
        ) : <div className="state-hero">
          <img className="flag lg" src={flagUrl(p.state)} alt={`${p.info.name} flag`} />
          <div>
            <div className="label">{eyebrow || p.info.nick}</div>
            <div className="hello">Hello <span className="place">{placeName(p.state, p.city)}</span></div>
          </div>
        </div>}
        {title && <h1 className="mb-3">{title}</h1>}
        {children}
      </div>
    </section>
    )
  );
}
