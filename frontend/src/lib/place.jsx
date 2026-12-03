import React, { createContext, useContext, useEffect, useMemo, useState } from 'react';
import { STATES } from '../data/states.js';
import { api } from './api.js';

/*
 * The visitor's chosen state and city. Drives the "Hello{Place}" logo, the colour theme
 * (each state has its own palette) and every directory query.
 * Live cities come from the API (any city with published listings), so the list grows by itself.
 */
const PlaceCtx = createContext(null);
const KEY = 'hb.place';

function load() {
  try { const p = JSON.parse(localStorage.getItem(KEY) || 'null'); if (p && STATES[p.state]) return p; } catch { /* ignore */ }
  return { state: 'AZ', city: 'Phoenix' };
}

export function PlaceProvider({ children }) {
  const [place, setPlaceState] = useState(load);
  const [live, setLive] = useState([]);          // [{state, city, listings}]
  const [stats, setStats] = useState(null);

  useEffect(() => {
    api('/api/businesses/live-cities').then(d => setLive(Array.isArray(d) ? d : [])).catch(() => {});
    api('/api/stats').then(d => setStats(d && typeof d === 'object' && !d.detail ? d : null)).catch(() => {});
  }, []);

  const s = STATES[place.state];
  // One calm colour theme for every state (see :root in app.css); each state keeps its own photo and flag.

  const value = useMemo(() => {
    const liveStates = new Set(live.map(c => c.state));
    const citiesFor = code => {
      const st = STATES[code];
      const names = new Map(st.cities.map(c => [c.name, { name: c.name, listings: 0 }]));
      live.filter(c => c.state === code).forEach(c => names.set(c.city, { name: c.city, listings: c.listings }));
      return [...names.values()].sort((a, b) => (b.listings > 0) - (a.listings > 0) || a.name.localeCompare(b.name));
    };
    return {
      ...place, info: s, live, stats,
      isLiveState: code => liveStates.has(code) || STATES[code].live,
      citiesFor,
      setPlace: (state, city = '') => {
        const next = { state, city };
        setPlaceState(next);
        try { localStorage.setItem(KEY, JSON.stringify(next)); } catch { /* ignore */ }
      },
    };
  }, [place, live, stats, s]);

  return <PlaceCtx.Provider value={value}>{children}</PlaceCtx.Provider>;
}

export const usePlace = () => useContext(PlaceCtx);
