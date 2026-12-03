import React from 'react';
import { STATE_CODES, STATES, flagUrl } from '../data/states.js';
import { usePlace } from '../lib/place.jsx';

/** State + city selectors. Live places (with listings) are marked with a dot. */
export default function PlacePicker({ compact = false, onChange }) {
  const p = usePlace();
  const cities = p.citiesFor(p.state);
  const change = (state, city) => { p.setPlace(state, city); onChange?.(state, city); };
  return (
    <div className={`d-flex align-items-center gap-2 state-switch ${compact ? '' : 'flex-wrap'}`}>
      <img className="flag-sm" src={flagUrl(p.state)} alt="" aria-hidden="true" />
      <select aria-label="Choose your state" className="form-select form-select-sm" value={p.state}
        onChange={e => { const st = e.target.value; const first = p.citiesFor(st).find(c => c.listings > 0); change(st, first ? first.name : ''); }}>
        {STATE_CODES.map(c => <option key={c} value={c}>{p.isLiveState(c) ? '● ' : ''}{STATES[c].name}</option>)}
      </select>
      <select aria-label="Choose your city" className="form-select form-select-sm" value={p.city}
        onChange={e => change(p.state, e.target.value)}>
        <option value="">All of {STATES[p.state].name}</option>
        {cities.map(c => <option key={c.name} value={c.name}>{c.listings > 0 ? `● ${c.name} (${c.listings})` : c.name}</option>)}
      </select>
    </div>
  );
}
