/**
 * Launch offer (front end). Turn it off with enabled: false, or set endsOn (YYYY-MM-DD) and it
 * hides itself the day after. The real discount is applied by Stripe: create a coupon with the same
 * percent and duration, add a promotion code named promoCode, and allow promotion codes on your
 * Payment Links. We pre-fill the code on every Stripe link while the offer is on.
 */
export const OFFER = {
  enabled: true,
  percent: 10,
  months: 12,            // how long the discount lasts on monthly plans
  endsOn: '',            // e.g. '2027-01-31'; empty = no end date shown
  promoCode: 'LAUNCH10', // Stripe promotion code (must exist in Stripe)
};

export function offerActive(now = new Date()) {
  if (!OFFER.enabled) return false;
  if (!OFFER.endsOn) return true;
  return now <= new Date(`${OFFER.endsOn}T23:59:59`);
}

export const offerCents = cents => Math.round(cents * (100 - OFFER.percent) / 100);

export const usd = cents => (cents / 100).toLocaleString('en-US', {
  style: 'currency', currency: 'USD', minimumFractionDigits: cents % 100 ? 2 : 0, maximumFractionDigits: 2,
});

export const offerEndsText = () => OFFER.endsOn
  ? new Date(`${OFFER.endsOn}T12:00:00`).toLocaleDateString('en-US', { month: 'long', day: 'numeric', year: 'numeric' })
  : '';

/** Adds the promotion code to a Stripe Payment Link while the offer is on. */
export function withPromo(url) {
  if (!url || !offerActive() || !OFFER.promoCode) return url;
  try { const u = new URL(url); u.searchParams.set('prefilled_promo_code', OFFER.promoCode); return u.toString(); }
  catch { return url; }
}
