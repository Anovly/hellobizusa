// Drawn capital-city skylines: original illustrations generated in code.
// Used as the hero background for every state without a supplied photo.
import { STATES, shade } from '../data/states';

export const RIDGES = {
    mountains:'M0,75 L120,45 L220,70 L340,18 L460,65 L560,40 L680,80 L800,28 L920,68 L1040,38 L1160,72 L1280,32 L1440,65 L1440,110 L0,110 Z',
    hills:'M0,80 C180,40 360,40 540,75 C720,105 900,45 1080,60 C1260,75 1350,55 1440,60 L1440,110 L0,110 Z',
    plains:'M0,85 L300,85 L340,60 L520,60 L560,85 L900,85 L930,70 L1050,70 L1080,85 L1440,85 L1440,110 L0,110 Z',
    waves:'M0,80 C120,60 240,100 360,80 C480,60 600,100 720,80 C840,60 960,100 1080,80 C1200,60 1320,100 1440,80 L1440,110 L0,110 Z',
    skyline:'M0,90 L200,90 L200,70 L260,70 L260,90 L560,90 L600,62 L640,52 L680,62 L720,90 L860,90 L860,40 L871,18 L882,40 L882,90 L1000,90 L1000,75 L1080,75 L1080,90 L1440,90 L1440,110 L0,110 Z'
  };
  // ================= Simplified state flags drawn inline (always visible, even offline) =================
  const FR = (x,y,w,h,f) => `<rect x="${x}" y="${y}" width="${w}" height="${h}" fill="${f}"/>`;
  const FBG = f => FR(0,0,60,40,f);
  function FST(cx, cy, R, f, n = 5){ let p = ''; for (let i = 0; i < n * 2; i++){ const a = -Math.PI/2 + i * Math.PI / n, r = i % 2 ? R * 0.42 : R; p += (i ? 'L' : 'M') + (cx + r * Math.cos(a)).toFixed(2) + ' ' + (cy + r * Math.sin(a)).toFixed(2); } return `<path d="${p}Z" fill="${f}"/>`; }
  const FSEAL = (ring, inner, cx = 30, cy = 20, r = 10) => `<circle cx="${cx}" cy="${cy}" r="${r}" fill="${inner}" stroke="${ring}" stroke-width="1.6"/><circle cx="${cx}" cy="${cy}" r="${(r*0.62).toFixed(1)}" fill="none" stroke="${ring}" stroke-width="0.8"/>`;
  const FSEALFLAG = (b, ring, inner) => FBG(b) + FSEAL(ring, inner);
  const FRING = (cx, cy, rad, n, R, f, start = -90) => Array.from({length:n}, (_, i) => { const a = (start + i * 360 / n) * Math.PI / 180; return FST(cx + rad * Math.cos(a), cy + rad * Math.sin(a), R, f); }).join('');
  const FSALTIRE = c => `<path d="M0 0L60 40M60 0L0 40" stroke="${c}" stroke-width="6.5"/>`;
  const NAVY = '#1B3F9E', GOLD = '#E8B84A';
  const AZRAYS = () => { let s = FR(0,0,60,20,'#FFD700'); for (let i = 0; i < 13; i += 2){ const a0 = Math.PI + i * Math.PI / 13, a1 = a0 + Math.PI / 13; s += `<path d="M30 20L${(30+60*Math.cos(a0)).toFixed(1)} ${(20+60*Math.sin(a0)).toFixed(1)}L${(30+60*Math.cos(a1)).toFixed(1)} ${(20+60*Math.sin(a1)).toFixed(1)}Z" fill="#BF0A30"/>`; } return s; };
  const UNION = `${FR(0,0,26,20,'#012169')}<path d="M0 0L26 20M26 0L0 20" stroke="#fff" stroke-width="4"/><path d="M0 0L26 20M26 0L0 20" stroke="#C8102E" stroke-width="1.4"/>${FR(10,0,6,20,'#fff')}${FR(0,7,26,6,'#fff')}${FR(11.5,0,3,20,'#C8102E')}${FR(0,8.5,26,3,'#C8102E')}`;

function rngFor(code){ let h = 2166136261; for (const c of code) h = Math.imul(h ^ c.charCodeAt(0), 16777619); return () => ((h = Math.imul(h ^ (h >>> 15), 2246822507) ^ Math.imul(h ^ (h >>> 13), 3266489909)) >>> 0) / 4294967296; }
const SB = 260; // skyline base line
export function skyline(code, palette) {   // palette (optional): { sun, gold } to draw in other colours
    const s = palette ? { ...STATES[code], ...palette } : STATES[code], rnd = rngFor(code);
    const ink = shade(s.sun, -0.72), far = shade(s.sun, -0.45), lit = s.gold;
    const B = (x, w, h, f = ink) => `<rect x="${x}" y="${SB - h}" width="${w}" height="${h}" fill="${f}"/>`;
    const win = (x, w, h) => { let o = ''; for (let y = SB - h + 10; y < SB - 12; y += 14) for (let xx = x + 6; xx < x + w - 8; xx += 11) if (rnd() < 0.32) o += `<rect x="${xx}" y="${y}" width="4" height="6" fill="${lit}" opacity=".85"/>`; return o; };
    const tower = (x, w, h, f) => B(x, w, h, f) + win(x, w, h);
    const dome = (cx, k = 1, domeFill = ink) => `<rect x="${cx - 80*k}" y="${SB - 40*k}" width="${160*k}" height="${40*k}" fill="${ink}"/><rect x="${cx - 30*k}" y="${SB - 64*k}" width="${60*k}" height="${24*k}" fill="${ink}"/><path d="M${cx - 34*k} ${SB - 64*k}A${34*k} ${40*k} 0 0 1 ${cx + 34*k} ${SB - 64*k}Z" fill="${domeFill}"/><rect x="${cx - 5*k}" y="${SB - 120*k}" width="${10*k}" height="${16*k}" fill="${ink}"/><circle cx="${cx}" cy="${SB - 124*k}" r="${4*k}" fill="${ink}"/>`;
    const obelisk = (cx, h, w) => `<path d="M${cx - w/2} ${SB}L${cx - w/2 + 3} ${SB - h + 14}L${cx} ${SB - h}L${cx + w/2 - 3} ${SB - h + 14}L${cx + w/2} ${SB}Z" fill="${ink}"/>`;
    const palm = (x, h) => `<path d="M${x} ${SB}Q${x + 6} ${SB - h/2} ${x + 2} ${SB - h}" stroke="${ink}" stroke-width="5" fill="none"/>` + [[-34,6],[-26,-10],[0,-16],[26,-10],[34,6]].map(([dx, dy]) => `<path d="M${x + 2} ${SB - h}q${dx/2} ${dy - 10} ${dx} ${dy + 6}" stroke="${ink}" stroke-width="5" fill="none" stroke-linecap="round"/>`).join('');
    const filler = (from, to, minH, maxH, skip = []) => { let o = '', x = from; while (x < to){ const w = 30 + rnd() * 40; if (!skip.some(([a, b]) => x + w > a && x < b)) o += tower(x, w, minH + rnd() * (maxH - minH)); x += w + 4 + rnd() * 14; } return o; };
    const mountains = d => `<path d="${d}" fill="${far}" opacity=".7"/>`;
    const WESTERN = 'M0 260L0 150L120 110L210 160L330 90L430 150L520 120L640 170L760 100L880 160L980 115L1100 165L1220 105L1340 150L1440 120L1440 260Z';
    let farL = '', near = '';
    switch (code){
      case 'AZ': // Phoenix: desert peaks, downtown towers, capitol, palms
        farL = mountains('M0 260L0 170L150 150L240 120Q300 95 330 130Q360 110 400 140L520 165L700 150L860 120L980 160L1120 135L1260 165L1440 140L1440 260Z');
        near = filler(480, 1060, 70, 150, [[690, 770]]) + tower(700, 66, 205) + tower(780, 56, 160) + dome(330, 0.7, s.sun) + palm(430, 140) + palm(470, 118) + palm(1100, 150) + palm(1150, 126) + filler(1180, 1440, 40, 90) + filler(0, 250, 40, 80); break;
      case 'NY': // Albany: Empire State Plaza
        near = filler(120, 300, 50, 100) + `<rect x="300" y="${SB - 70}" width="150" height="70" fill="${ink}"/>` + [300, 430].map(x => `<rect x="${x}" y="${SB - 95}" width="20" height="95" fill="${ink}"/><path d="M${x} ${SB - 95}L${x + 10} ${SB - 115}L${x + 20} ${SB - 95}Z" fill="${ink}"/>`).join('') +
          [540, 590, 860, 910].map(x => tower(x, 34, 128)).join('') + tower(690, 62, 218) + `<rect x="1022" y="${SB - 42}" width="18" height="42" fill="${ink}"/><ellipse cx="1031" cy="${SB - 62}" rx="52" ry="24" fill="${ink}"/>` + filler(1110, 1440, 40, 110); break;
      case 'TX': // Austin: capitol dome, pointed crown tower, stacked "Jenga" tower
        near = filler(80, 620, 60, 150) + dome(720, 1.3) + `<path d="M712 ${SB - 160}L720 ${SB - 178}L728 ${SB - 160}Z" fill="${ink}"/>` + tower(940, 52, 180) + `<path d="M940 ${SB - 180}L966 ${SB - 222}L992 ${SB - 180}Z" fill="${ink}"/>` +
          [0, 1, 2, 3, 4, 5, 6].map(i => `<rect x="${1040 + (i % 2) * 10}" y="${SB - 34 * (i + 1)}" width="58" height="34" fill="${ink}"/>`).join('') + filler(1130, 1440, 50, 130); break;
      case 'DC': // Capitol and Washington Monument
        near = filler(40, 360, 30, 70) + dome(560, 1.35) + obelisk(950, 235, 28) + `<rect x="1150" y="${SB - 44}" width="140" height="44" fill="${ink}"/><rect x="1140" y="${SB - 52}" width="160" height="10" fill="${ink}"/>` + filler(1320, 1440, 30, 60); break;
      case 'GA': // Atlanta: spire tower, round hotel tower, gold-domed capitol
        near = filler(60, 340, 60, 140) + dome(420, 0.9, s.gold) + tower(620, 52, 170) + `<ellipse cx="646" cy="${SB - 170}" rx="26" ry="8" fill="${ink}"/>` + tower(800, 62, 205) + `<path d="M800 ${SB - 205}L831 ${SB - 248}L862 ${SB - 205}Z" fill="${s.gold}"/><rect x="829" y="${SB - 268}" width="4" height="22" fill="${ink}"/>` + filler(890, 1440, 60, 170); break;
      case 'CO': // Denver: Rocky Mountains, rounded-top tower, gold dome
        farL = mountains('M0 260L0 140L90 90L170 140L260 60L350 130L450 80L560 140L660 70L760 130L860 85L980 150L1080 75L1190 135L1300 90L1440 130L1440 260Z');
        near = filler(80, 360, 50, 110) + dome(450, 0.9, s.gold) + tower(700, 70, 160) + `<path d="M700 ${SB - 160}A35 30 0 0 1 770 ${SB - 160}Z" fill="${ink}"/>` + tower(800, 58, 200) + filler(880, 1440, 60, 150); break;
      case 'MA': // Boston: glass slab tower, antenna tower, gold-domed State House
        near = filler(40, 340, 50, 110) + dome(420, 0.8, s.gold) + tower(640, 56, 188) + `<rect x="666" y="${SB - 230}" width="4" height="42" fill="${ink}"/>` + tower(780, 46, 215) + filler(860, 1440, 50, 140); break;
      case 'CA': // Sacramento: Tower Bridge, capitol, palms
        near = filler(0, 230, 40, 90) + tower(260, 30, 150) + tower(390, 30, 150) + `<rect x="230" y="${SB - 48}" width="230" height="12" fill="${ink}"/>` + palm(520, 130) + dome(720, 1.0) + palm(880, 140) + filler(940, 1440, 60, 160); break;
      case 'HI': // Honolulu: Diamond Head, palms, low towers
        farL = mountains('M760 260L860 170Q960 120 1080 150Q1180 160 1260 200L1440 230L1440 260Z');
        near = filler(60, 700, 50, 150) + palm(300, 150) + palm(360, 120) + palm(740, 140) + palm(800, 110) + palm(1300, 130) + palm(1360, 100); break;
      case 'FL': // Tallahassee: capitol tower and historic capitol with striped awnings
        near = filler(60, 430, 40, 100) + dome(560, 0.75) + [520, 545, 570, 595].map((x, i) => `<rect x="${x}" y="${SB - 34}" width="20" height="10" fill="${i % 2 ? '#fff' : '#C8102E'}" opacity=".85"/>`).join('') +
          tower(700, 72, 195) + tower(660, 36, 90) + tower(776, 36, 90) + palm(880, 120) + filler(940, 1440, 40, 110); break;
      default: { // Generated downtown with the capitol dome in the middle
        if (s.ridge === 'mountains') farL = mountains(WESTERN);
        const tall = 2 + Math.floor(rnd() * 3);
        near = filler(0, 600, 40, 130) + dome(720, 0.85 + rnd() * 0.3) + filler(840, 1440, 40, 130);
        for (let i = 0; i < tall; i++){ const x = 880 + i * 90 + rnd() * 40; near += tower(x, 48 + rnd() * 20, 160 + rnd() * 50); }
      }
    }
    return farL + near;
  }

