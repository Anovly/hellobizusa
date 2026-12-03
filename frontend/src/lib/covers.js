/*
 * Category pictures for listing cards and the "View details" window.
 * Files live in /public/covers. Where a category has several pictures, cards take turns
 * (by position in the list) so neighbours look different. Each picture has a matching
 * button colour, used for "View details", Call and Directions.
 */
const COLOR = { dark: '#1F3B36', sage: '#5E6B4C', cream: '#3E5B3A' };
const three = (name, ext) => ['dark', 'sage', 'cream'].map(v => ({ src: `/covers/${name}-${v}.${ext}`, color: COLOR[v] }));

const SETS = {
  restaurant: three('restaurant', 'webp'),
  cafe: [{ src: '/covers/cafe.webp', color: COLOR.sage }],
  hair: [{ src: '/covers/hair.webp', color: COLOR.cream }],
  beauty: [{ src: '/covers/beauty.webp', color: COLOR.cream }],
  health: [{ src: '/covers/health-cream.webp', color: COLOR.cream }, { src: '/covers/health-sage.webp', color: COLOR.sage }],
  home: three('home', 'webp'),
  bakery: three('bakery', 'svg'),
  bar: three('bar', 'svg'),
  market: three('market', 'svg'),
  shop: three('shop', 'svg'),
  hotel: three('hotel', 'svg'),
  auto: three('auto', 'svg'),
  pro: three('pro', 'svg'),
  store: three('store', 'svg'),
};

const BY_CATEGORY = {
  'Restaurants': 'restaurant', 'Cafés & Coffee': 'cafe', 'Bakeries & Desserts': 'bakery', 'Bars & Breweries': 'bar',
  'Markets': 'market', 'Shops & Retail': 'shop', 'Home Services': 'home', 'Automotive': 'auto',
  'Professional': 'pro', 'Hotels & Stays': 'hotel',
};

function setFor(b) {
  if (b.category === 'Health & Beauty') {
    const t = `${b.subtitle || ''} ${(b.tags || []).join(' ')} ${b.name || ''}`.toLowerCase();
    if (/nail|spa\b|spas|beauty|lash|brow|skin|esthetic|massage|makeup|wax/.test(t)) return 'beauty';
    if (/hair|barber|braid|\blocs?\b|salon|stylist/.test(t)) return 'hair';
    return 'health';
  }
  return BY_CATEGORY[b.category] || 'store';
}

const hash = s => [...String(s || '')].reduce((a, c) => (a * 31 + c.charCodeAt(0)) >>> 0, 7);

/** { src, color } for a business. Pass the card's position so neighbours alternate. */
export function coverFor(b, index) {
  const set = SETS[setFor(b)];
  const n = Number.isInteger(index) ? index : hash(b.id);
  return set[n % set.length];
}
