import React, { useState } from 'react';
import { FeatureItem } from '../components/InfoTip.jsx';
import { OfferBanner, OfferPrice } from '../components/Offer.jsx';
import { offerActive, OFFER } from '../lib/offer.js';
import { PackageCards } from './WebsiteDev.jsx';
import { ErrorBox, Spinner, useLoad } from '../components/Common.jsx';
import { api } from '../lib/api.js';
import { useAuth } from '../lib/auth.jsx';
import { Link, navigate, useLocation } from '../lib/router.jsx';
import { safeUrl, useTitle } from '../lib/format.js';
import { CONSULT_BOOKING_URL } from '../config.js';

/** Static marketing plans (no checkout yet: "Get started" goes to the contact form). */
const MARKETING = [
  { name: 'Visibility', price: '$99', cents: 9900, per: '/mo', features: ['Google Business Profile care', 'Consistent listings everywhere', 'AI-readable business data', 'Monthly visibility report'] },
  { name: 'Growth', price: '$249', cents: 24900, per: '/mo', popular: true, features: ['Everything in Visibility', '8 social posts a month', 'Review-reply drafts', '1 short video a month', 'AI chat on your website'] },
  // Not offered yet. Uncomment when the service is ready:
  // { name: 'AI Front Desk', price: '$199', per: '/mo add-on', features: ['AI chat on your website', 'Answers social messages', 'After-hours AI phone receptionist', 'Bookings and leads to your inbox'] },
  // { name: 'Pro', price: '$499', per: '/mo', features: ['Growth + AI Front Desk', 'Website refresh', 'Local ad management', 'Ad spend billed separately'] },
];

export function PlanCards({ plans, onChoose, busyPlan }) {
  return (
    <div className="row g-4">
      {plans.map(p => (
        <div className="col-md-6 col-xl-3" key={p.plan}>
          <div className={`price-card d-flex flex-column ${p.plan === 'FEATURED' ? 'popular' : ''} ${p.current ? 'current' : ''}`}>
            {p.plan === 'FEATURED' && <span className="ribbon">Most popular</span>}
            <h3 className="h5 fw-bold">{p.name}</h3>
            {p.monthlyPriceCents > 0
              ? <OfferPrice cents={p.monthlyPriceCents} per="/mo" monthly label={p.priceLabel.replace('/mo', '')} />
              : <><div className="price">{p.priceLabel.replace('/mo', '')}</div>{offerActive() && <div className="offer-note">Free forever</div>}</>}
            <ul className="flex-grow-1">{p.features.map(f => <FeatureItem key={f} f={f} />)}</ul>
            {p.current
              ? <button className="btn btn-light w-100" disabled><i className="bi bi-check-circle me-1" />Your current plan</button>
              : <button className={`btn w-100 ${p.plan === 'FEATURED' ? 'btn-sun' : 'btn-outline-sun'}`} disabled={busyPlan === p.plan} onClick={() => onChoose(p)}>
                  {busyPlan === p.plan ? 'Please wait…' : p.monthlyPriceCents === 0 ? 'List free' : `Choose ${p.name}`}</button>}
          </div>
        </div>
      ))}
    </div>
  );
}

export default function Pricing() {
  useTitle('Pricing');
  const { query } = useLocation();
  const [tab, setTab] = useState(query.get('tab') || 'web');
  const { user, isAdmin } = useAuth();
  const plans = useLoad(() => api('/api/plans'), [user?.id]);
  const packages = useLoad(() => api('/api/webdev/packages'), []);
  const choose = p => navigate(user && !isAdmin ? `/portal/plan?plan=${p.plan}` : `/register?plan=${p.plan}`);
  const T = ({ id, children }) => (
    <li className="nav-item" role="presentation"><button className={`nav-link ${tab === id ? 'active' : ''}`} role="tab" aria-selected={tab === id} onClick={() => setTab(id)}>{children}</button></li>
  );
  return (
    <div className="container py-5">
      <div className="text-center mb-4">
        <div className="eyebrow">Pricing</div>
        <h1 className="section-title">Start free. Grow when you're ready.</h1>
      </div>
      <OfferBanner />
      {safeUrl(CONSULT_BOOKING_URL) && (
        <div className="info-block text-center mb-4">
          <div className="fw-bold mb-1">Not sure which service fits your business?</div>
          <p className="small mb-3">Book a free 15-minute call to talk about websites, your directory listing, or digital and AI marketing. No cost, no obligation.</p>
          <a className="btn btn-sun" href={safeUrl(CONSULT_BOOKING_URL)} target="_blank" rel="noopener noreferrer">
            <i className="bi bi-calendar-check me-2" />Book a free consultation</a>
        </div>
      )}
      <ul className="nav nav-pills justify-content-center mb-4 gap-2" role="tablist">
        <T id="web">Website development</T><T id="list">Directory listing</T><T id="mkt">AI marketing services</T>
      </ul>
      {tab === 'web' && (packages.loading ? <Spinner /> : <><ErrorBox error={packages.error} />{packages.data && <PackageCards packages={packages.data} />}
        <p className="text-center small mt-3"><Link to="/website-development">Not sure? Chat with our AI business analyst →</Link></p></>)}
      {tab === 'list' && (plans.loading ? <Spinner /> : <><ErrorBox error={plans.error} />{plans.data && <PlanCards plans={plans.data} onChoose={choose} />}
        <p className="text-center small text-muted-2 mt-3">Switch plans any time from your owner portal. Paid plans are billed monthly through Stripe.</p></>)}
      {tab === 'mkt' && (
        <>
          <div className="row g-4 justify-content-center">
            {MARKETING.map(m => (
              <div className="col-md-6 col-xl-3" key={m.name}>
                <div className={`price-card d-flex flex-column ${m.popular ? 'popular' : ''}`}>
                  {m.popular && <span className="ribbon">Best value</span>}
                  <h3 className="h5 fw-bold">{m.name}</h3>
                  <OfferPrice cents={m.cents} per={m.per} monthly label={m.price} />
                  <ul className="flex-grow-1">{m.features.map(f => <FeatureItem key={f} f={f} />)}</ul>
                  <Link to={`/contact?topic=${encodeURIComponent(m.name + ' plan')}`} className={`btn w-100 ${m.popular ? 'btn-sun' : 'btn-outline-sun'}`}>Get started</Link>
                </div>
              </div>
            ))}
          </div>
          <p className="text-center small text-muted-2 mt-3">Need a new website? <Link to="/website-development">Websites start at $997</Link>.</p>
        </>
      )}
    </div>
  );
}
