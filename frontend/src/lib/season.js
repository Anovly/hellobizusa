/**
 * Holiday decor switch (front end only).
 *   mode 'auto' → shows between `from` and `to` (month-day, repeats every year)
 *   mode 'on'   → always show        mode 'off' → never show
 * Preview any time with ?holiday=on (or ?holiday=off) in the address bar.
 */
export const HOLIDAY = { mode: 'auto', from: '12-01', to: '01-02' };

export function isHoliday(now = new Date()) {
  const q = typeof window !== 'undefined' ? new URLSearchParams(window.location.search).get('holiday') : null;
  if (q === 'on') return true;
  if (q === 'off') return false;
  if (HOLIDAY.mode === 'on') return true;
  if (HOLIDAY.mode === 'off') return false;
  const md = (now.getMonth() + 1) * 100 + now.getDate();
  const num = s => { const [m, d] = s.split('-').map(Number); return m * 100 + d; };
  const from = num(HOLIDAY.from), to = num(HOLIDAY.to);
  return from <= to ? md >= from && md <= to : md >= from || md <= to;   // wraps over New Year
}
