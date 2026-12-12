import React from 'react';
import { OFFER, offerActive, offerCents, offerEndsText, usd } from '../lib/offer.js';

/** "Launch offer: 10% off" banner at the top of the pricing sections. */
export function OfferBanner() {
  if (!offerActive()) return null;
  return (
    <div className="offer-banner" role="note">
      <div className="offer-big">{OFFER.percent}% OFF</div>
      <div className="offer-line">Limited time. Hurry!</div>
    </div>
  );
}

/** Price block: regular price crossed out, "Save 10%", the offer price, and how long it lasts. */
export function OfferPrice({ cents, per = '', monthly = false, label }) {
  if (!offerActive() || !cents) {
    return <div className="price">{label}{per && <small>{per}</small>}</div>;
  }
  return (
    <>
      <div className="offer-was"><s>{usd(cents)}</s><span className="offer-save">Save {OFFER.percent}%</span></div>
      <div className="price">{usd(offerCents(cents))}{per && <small>{per}</small>}</div>
      <div className="offer-note">{monthly ? `First ${OFFER.months} months, then ${usd(cents)}${per}` : 'One-time price'}</div>
    </>
  );
}
