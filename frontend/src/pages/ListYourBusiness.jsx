import React from 'react';
import Hero from '../components/Hero.jsx';
import { ContactForm } from './Contact.jsx';
import { Link } from '../lib/router.jsx';
import { useAuth } from '../lib/auth.jsx';
import { useTitle } from '../lib/format.js';

export default function ListYourBusiness() {
  useTitle('List your business');
  const { user } = useAuth();
  const steps = [
    ['Create your free account', 'Email, phone and a password. We confirm both with a code.'],
    ['Add your business', 'Paste your website and our AI drafts the listing, or fill it in yourself.'],
    ['Add registration details', 'Only registered businesses are published. We never ask for your EIN.'],
    ['We review and publish', 'You get a request number and see the status in your portal.'],
  ];
  return (
    <>
      <Hero compact eyebrow="For business owners" title="Get found by more local customers">
        <p className="lead mb-3">Listing is free. Paid plans add photos, a short video, coupons and top placement.</p>
        <Link to={user ? '/portal/new' : '/register'} className="btn btn-sun btn-lg">{user ? 'Add a business' : 'Create a free account'}</Link>
      </Hero>
      <div className="container py-5">
        <div className="row g-4 mb-5">
          {steps.map(([t, d], i) => (
            <div className="col-md-6 col-xl-3" key={t}>
              <div className="d-flex gap-3"><div className="step-num">{i + 1}</div><div><div className="fw-bold">{t}</div><div className="small text-muted-2">{d}</div></div></div>
            </div>
          ))}
        </div>
        <div className="row g-4">
          <div className="col-lg-6">
            <div className="tool-card card p-4">
              <div className="eyebrow">Free</div>
              <h2 className="h4 fw-bold">Request your free AI Visibility Score</h2>
              <p className="small text-muted-2">We check how easily Google, maps and AI assistants (ChatGPT, Gemini, Siri) can find and describe your business, and email you a simple report with fixes.</p>
              <ContactForm kind="SCORE" />
            </div>
          </div>
          <div className="col-lg-6">
            <div className="tool-card card p-4 h-100">
              <h2 className="h4 fw-bold">Already listed?</h2>
              <p className="small text-muted-2">Our team adds some businesses from public sources. Find yours in the directory and press <b>Claim this business</b> to take it over and add photos, coupons and your website.</p>
              <Link to="/directory/all" className="btn btn-outline-sun">Find my business</Link>
              <hr />
              <h2 className="h5 fw-bold">Need a website too?</h2>
              <p className="small text-muted-2">Landing pages from $997, small-business sites up to 5 pages from $1,497.</p>
              <Link to="/website-development" className="btn btn-sun">Website packages</Link>
            </div>
          </div>
        </div>
      </div>
    </>
  );
}
