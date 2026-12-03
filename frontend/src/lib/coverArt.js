// Temporary cover drawings for listings without a photo (white line art on the category gradient).
const W = 'fill="none" stroke="#fff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"';
const F = 'fill="rgba(255,255,255,.22)"';
export const ART = {
    pizza:`<svg viewBox="0 0 120 100"><circle cx="60" cy="50" r="38" ${F}/><circle cx="60" cy="50" r="38" ${W}/><circle cx="60" cy="50" r="31" ${W} stroke-width="2"/>
      <path d="M60 50L60 12M60 50L93 31M60 50L93 69M60 50L60 88M60 50L27 69M60 50L27 31" ${W} stroke-width="2"/>
      <g fill="#fff"><circle cx="70" cy="30" r="4"/><circle cx="80" cy="52" r="4"/><circle cx="66" cy="72" r="4"/><circle cx="45" cy="64" r="4"/><circle cx="42" cy="40" r="4"/><circle cx="54" cy="24" r="3"/></g></svg>`,
    steak:`<svg viewBox="0 0 140 100"><ellipse cx="70" cy="56" rx="44" ry="32" ${F}/><ellipse cx="70" cy="56" rx="44" ry="32" ${W}/>
      <path d="M48 50c4-14 22-18 34-12s16 18 8 26-26 8-34 2-10-10-8-16z" fill="rgba(255,255,255,.35)" stroke="#fff" stroke-width="3"/>
      <path d="M62 50l14 10M68 44l14 10" ${W} stroke-width="2"/>
      <path d="M14 22v24M10 22v12a4 4 0 008 0V22M14 46v40" ${W}/><path d="M126 22c-8 6-8 22 0 26v38" ${W}/></svg>`,
    tacos:`<svg viewBox="0 0 140 100"><path d="M20 72a50 50 0 01100 0z" ${F}/><path d="M20 72a50 50 0 01100 0" ${W}/>
      <path d="M28 64c6-6 10 2 16-4s10 2 16-4 10 2 16-4 10 2 16-4 10 2 14-2" ${W} stroke-width="2.5"/>
      <g fill="#fff"><circle cx="44" cy="48" r="3"/><circle cx="62" cy="40" r="3"/><circle cx="80" cy="42" r="3"/><circle cx="96" cy="50" r="3"/></g>
      <path d="M14 72h112" ${W}/><path d="M58 86h24" ${W} stroke-width="2"/></svg>`,
    beer:`<svg viewBox="0 0 140 100"><g transform="translate(18 14)"><rect x="0" y="16" width="40" height="64" rx="6" ${F}/><rect x="0" y="16" width="40" height="64" rx="6" ${W}/>
      <path d="M40 30h8a8 8 0 018 8v18a8 8 0 01-8 8h-8" ${W}/><path d="M-2 18c0-10 10-12 14-8 4-8 18-6 18 2 6-4 14 0 12 6" ${W}/><path d="M12 34v34M28 34v34" ${W} stroke-width="2"/></g>
      <g transform="translate(78 22) rotate(8)"><rect x="0" y="16" width="34" height="54" rx="6" ${F}/><rect x="0" y="16" width="34" height="54" rx="6" ${W}/>
      <path d="M34 28h6a7 7 0 017 7v14a7 7 0 01-7 7h-6" ${W}/><path d="M-2 18c0-8 8-10 12-6 4-6 16-4 15 2 5-2 11 1 9 5" ${W}/></g></svg>`,
    sports:`<svg viewBox="0 0 140 100"><rect x="18" y="12" width="104" height="62" rx="6" ${F}/><rect x="18" y="12" width="104" height="62" rx="6" ${W}/>
      <path d="M56 88h28M70 74v14" ${W}/><circle cx="70" cy="43" r="17" ${W}/><path d="M53 43h34M70 26c-8 10-8 24 0 34M70 26c8 10 8 24 0 34" ${W} stroke-width="2"/>
      <path d="M30 22l6 6M110 22l-6 6" ${W} stroke-width="2"/></svg>`,
    market:`<svg viewBox="0 0 140 100"><path d="M22 40h96v50H22z" ${F}/><path d="M22 40v50h96V40" ${W}/>
      <path d="M16 40l10-26h88l10 26" ${W}/><path d="M16 40q9 10 18 0q9 10 18 0q9 10 18 0q9 10 18 0q9 10 18 0q9 10 18 0" ${W}/>
      <path d="M36 90V60h22v30" ${W}/><rect x="70" y="56" width="36" height="20" rx="3" ${W}/>
      <path d="M78 70l6-8 6 8M92 70l5-6 5 6" ${W} stroke-width="2"/></svg>`,
    soul:`<svg viewBox="0 0 140 100"><ellipse cx="70" cy="58" rx="50" ry="30" ${F}/><ellipse cx="70" cy="58" rx="50" ry="30" ${W}/><ellipse cx="70" cy="58" rx="38" ry="21" ${W} stroke-width="2"/>
      <path d="M50 58c-6-14 10-26 24-20s14 22 4 28c-6 4-10 2-14 6l-8 8c-3 3-8-2-5-5l8-8c4-4 2-8-1-9z" fill="rgba(255,255,255,.35)" stroke="#fff" stroke-width="3" stroke-linejoin="round"/>
      <g fill="#fff"><circle cx="92" cy="54" r="4"/><circle cx="98" cy="62" r="4"/><circle cx="88" cy="64" r="4"/></g></svg>`,
    waffle:`<svg viewBox="0 0 140 100"><circle cx="60" cy="52" r="34" ${F}/><circle cx="60" cy="52" r="34" ${W}/>
      <path d="M38 30v44M52 20v64M68 20v64M82 30v44M28 38h64M26 52h68M28 66h64" ${W} stroke-width="2"/>
      <path d="M96 44c-2-12 12-18 20-10s2 20-8 20c-4 0-6 2-8 4l-6 8c-2 3-7 0-5-3l6-8c2-3 1-6 1-11z" fill="rgba(255,255,255,.35)" stroke="#fff" stroke-width="3" stroke-linejoin="round"/></svg>`,
    cafe:`<svg viewBox="0 0 140 100"><path d="M34 40h60v22a26 26 0 01-26 26h-8a26 26 0 01-26-26z" ${F}/><path d="M34 40h60v22a26 26 0 01-26 26h-8a26 26 0 01-26-26z" ${W}/>
      <path d="M94 48h6a10 10 0 010 20h-8" ${W}/><path d="M24 92h80" ${W}/>
      <path d="M52 30c-4-6 4-10 0-16M64 30c-4-6 4-10 0-16M76 30c-4-6 4-10 0-16" ${W} stroke-width="2.5"/></svg>`,
    restaurant:`<svg viewBox="0 0 140 100"><circle cx="70" cy="50" r="34" ${F}/><circle cx="70" cy="50" r="34" ${W}/><circle cx="70" cy="50" r="24" ${W} stroke-width="2"/>
      <path d="M20 16v26M14 16v14a6 6 0 0012 0V16M20 42v44" ${W}/><path d="M120 16c-9 6-9 26 0 30v40" ${W}/></svg>`,
    home:`<svg viewBox="0 0 140 100"><path d="M30 50l40-34 40 34v40H30z" ${F}/><path d="M22 56l48-40 48 40M32 48v42h76V48" ${W}/>
      <path d="M60 90V66h20v24" ${W}/><path d="M92 30v-12h10v20" ${W}/></svg>`,
    beauty:`<svg viewBox="0 0 140 100"><ellipse cx="56" cy="42" rx="26" ry="32" ${F}/><ellipse cx="56" cy="42" rx="26" ry="32" ${W}/><path d="M56 74v18M44 92h24" ${W}/>
      <circle cx="98" cy="74" r="8" ${W}/><circle cx="118" cy="74" r="8" ${W}/><path d="M102 67l22-46M114 67L92 21" ${W}/></svg>`,
    auto:`<svg viewBox="0 0 140 100"><path d="M18 66V52l14-4 12-18h48l16 18 14 4v14z" ${F}/><path d="M18 66V52l14-4 12-18h48l16 18 14 4v14H18z" ${W}/>
      <path d="M48 34l-8 14h60l-10-14z" ${W} stroke-width="2"/><circle cx="40" cy="68" r="10" fill="rgba(0,0,0,.15)" stroke="#fff" stroke-width="3"/><circle cx="100" cy="68" r="10" fill="rgba(0,0,0,.15)" stroke="#fff" stroke-width="3"/></svg>`,
    pro:`<svg viewBox="0 0 140 100"><rect x="22" y="30" width="96" height="58" rx="8" ${F}/><rect x="22" y="30" width="96" height="58" rx="8" ${W}/>
      <path d="M54 30v-8a6 6 0 016-6h20a6 6 0 016 6v8M22 54h96" ${W}/><rect x="62" y="48" width="16" height="12" rx="2" fill="#fff"/></svg>`,
    shop:`<svg viewBox="0 0 140 100"><path d="M24 40h92v50H24z" ${F}/><path d="M24 40v50h92V40M18 40l8-24h88l8 24z" ${W}/>
      <path d="M58 90V62h24v28" ${W}/></svg>`
  };

const CAT_ART = { 'Restaurants': 'restaurant', 'Cafés & Coffee': 'cafe', 'Bars & Breweries': 'beer', 'Markets': 'market',
  'Home Services': 'home', 'Health & Beauty': 'beauty', 'Automotive': 'auto', 'Professional': 'pro', 'Online coaching & courses': 'pro' };
export const artFor = b => ART[b.art] || ART[CAT_ART[b.category]] || ART.shop;
