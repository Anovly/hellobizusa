import React from 'react';

// Header with a picture on the right that fades into the background colour.
// All words and the picture come from src/data/groupBanners.js.
export default function GroupBanner({ banner, where, children }) {
  return (
    <section className="group-banner" style={{
      '--gb-bg': banner.background || '#F5F2EA',
      ...(banner.eyebrowColor && { '--gb-eyebrow': banner.eyebrowColor }),
      ...(banner.amharicColor && { '--gb-amharic': banner.amharicColor }),
    }}>
      <img className="group-banner-img" src={banner.image} alt={banner.alt || ''}
           style={{ objectPosition: banner.imagePosition || '50% 50%' }} />
      <div className="group-banner-fade" aria-hidden="true" />
      <div className="container position-relative">
        <div className="group-banner-text">
          {banner.eyebrow && <div className="group-banner-eyebrow">{banner.eyebrow}</div>}
          <h1>{banner.title}</h1>
          {banner.titleAmharic && <div className="group-banner-amharic" lang="am">{banner.titleAmharic}</div>}
          {where && <div className="group-banner-where">in {where}</div>}
          {banner.text && <p className="lead">{banner.text}</p>}
          {children}
        </div>
      </div>
      {banner.stripe?.length > 0 && (
        <div className="group-banner-stripe" aria-hidden="true">
          {banner.stripe.map((c, i) => <span key={i} style={{ background: c }} />)}
        </div>
      )}
    </section>
  );
}
