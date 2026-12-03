import React from 'react';
import { Field } from './Common.jsx';
import { STATE_CODES, STATES } from '../data/states.js';

export const EMPTY_BUSINESS = {
  name: '', legalName: '', registrationState: 'AZ', registrationNumber: '', entityType: 'LLC', category: 'Restaurants', subtitle: '',
  description: '', address: '', city: '', state: 'AZ', area: '', phone: '', website: '', hours: '', womenOwned: false,
  minorityOwned: '', online: false, topic: '', ownerNote: '', tags: '', highlights: '',
};

/** Manage view (API) -> form state. Lists are edited as comma-separated text. */
export function formFromManage(m) {
  const c = m.detail.card, d = m.detail;
  return {
    name: c.name || '', legalName: m.legalName || '', registrationState: m.registrationState || c.state || '', registrationNumber: m.registrationNumber || '',
    entityType: m.entityType || '', category: c.category, subtitle: c.subtitle || '', description: d.description || '', address: c.address || '',
    city: c.city || '', state: c.state || 'AZ', area: c.area || '', phone: c.phone || '', website: c.website || '', hours: d.hours || '',
    womenOwned: !!c.womenOwned, minorityOwned: c.minorityOwned || '', online: !!c.online, topic: c.topic || '', ownerNote: d.ownerNote || '',
    tags: (c.tags || []).join(', '), highlights: (d.highlights || []).join(', '),
  };
}

/** Form state -> BusinessForm JSON (blank strings become null, lists split on commas). */
export function formToApi(f) {
  const list = (s, max) => String(s || '').split(',').map(x => x.trim()).filter(Boolean).slice(0, max);
  const out = { ...f, tags: list(f.tags, 8), highlights: list(f.highlights, 6) };
  ['legalName', 'registrationState', 'registrationNumber', 'entityType', 'subtitle', 'description', 'address', 'area', 'phone', 'website', 'hours', 'minorityOwned', 'topic', 'ownerNote']
    .forEach(k => { if (!out[k]) out[k] = null; });
  if (out.website && !/^https?:\/\//i.test(out.website)) out.website = 'https://' + out.website;
  return out;
}

const ENTITY_TYPES = ['', 'LLC', 'Corporation', 'S Corporation', 'Sole proprietorship', 'Partnership', 'Nonprofit', 'Other'];

export default function BusinessFields({ form, setForm, errors, catalog, showRegistration = true }) {
  const states = STATE_CODES.map(c => ({ value: c, label: STATES[c].name }));
  const F = props => <Field form={form} setForm={setForm} errors={errors} {...props} />;
  return (
    <div className="row g-3">
      <div className="col-12"><h3 className="h6 fw-bold mb-0">About the business</h3></div>
      {F({ label: 'Business name', name: 'name', required: true, maxLength: 140, col: 'col-md-6' })}
      {F({ label: 'Category', name: 'category', as: 'select', options: catalog?.categories || [form.category], col: 'col-md-6' })}
      {F({ label: 'Short type line', name: 'subtitle', placeholder: 'Ethiopian · Vegan-friendly', maxLength: 120, col: 'col-md-6' })}
      {F({ label: 'Neighbourhood / area', name: 'area', placeholder: 'Downtown', maxLength: 80, col: 'col-md-6' })}
      {F({ label: 'Description', name: 'description', as: 'textarea', maxLength: 2000, help: '2-4 friendly sentences: what you offer and what makes you special.' })}
      {F({ label: 'A note from the owner (optional)', name: 'ownerNote', maxLength: 160 })}
      {F({ label: 'Tags (comma separated, up to 8)', name: 'tags', placeholder: 'injera, coffee ceremony, catering', col: 'col-md-6' })}
      {F({ label: 'Highlights (comma separated, up to 6)', name: 'highlights', placeholder: 'Outdoor patio, Family owned', col: 'col-md-6' })}

      <div className="col-12 mt-4"><h3 className="h6 fw-bold mb-0">Location &amp; contact</h3></div>
      {F({ label: 'Online business (serves customers nationwide)', name: 'online', type: 'checkbox' })}
      {form.online && F({ label: 'Online topic', name: 'topic', as: 'select', options: ['', ...(catalog?.onlineTopics || [])], col: 'col-md-6' })}
      {F({ label: 'Street address', name: 'address', maxLength: 200, required: !form.online, col: 'col-md-6' })}
      {F({ label: 'City', name: 'city', required: true, maxLength: 80, col: 'col-md-4' })}
      {F({ label: 'State', name: 'state', as: 'select', options: states, col: 'col-md-2' })}
      {F({ label: 'Phone', name: 'phone', type: 'tel', col: 'col-md-4' })}
      {F({ label: 'Website', name: 'website', type: 'url', placeholder: 'https://', help: 'No website yet? Leave empty; we show "Website coming soon".', col: 'col-md-4' })}
      {F({ label: 'Opening hours', name: 'hours', placeholder: 'Tue–Sun 11am–9pm', maxLength: 300, col: 'col-md-4' })}

      <div className="col-12 mt-4"><h3 className="h6 fw-bold mb-0">Ownership (optional, self-identified)</h3></div>
      {F({ label: 'Women-owned', name: 'womenOwned', type: 'checkbox', col: 'col-md-4' })}
      {F({ label: 'Diverse-owned label', name: 'minorityOwned', as: 'select', options: ['', ...(catalog?.minorityLabels || [])], col: 'col-md-8' })}

      {showRegistration && <>
        <div className="col-12 mt-4"><h3 className="h6 fw-bold mb-0">Business registration</h3>
          <div className="small text-muted-2">Required before publishing: we only list registered businesses. Find these on your state's business registry (e.g. Arizona Corporation Commission). We never ask for your EIN or SSN.</div></div>
        {F({ label: 'Legal name', name: 'legalName', maxLength: 160, col: 'col-md-6' })}
        {F({ label: 'Entity type', name: 'entityType', as: 'select', options: ENTITY_TYPES, col: 'col-md-6' })}
        {F({ label: 'State of registration', name: 'registrationState', as: 'select', options: [{ value: '', label: '—' }, ...states], col: 'col-md-6' })}
        {F({ label: 'State registration / entity number', name: 'registrationNumber', maxLength: 60, col: 'col-md-6' })}
      </>}
    </div>
  );
}
