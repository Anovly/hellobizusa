// Where the Spring Boot API lives. Empty = same origin (local dev uses the Vite proxy).
export const API_BASE = (import.meta.env?.VITE_API_BASE || '').replace(/\/+$/, '');

// Square (or other) booking page for free website consultations. Empty = the button stays hidden.
export const CONSULT_BOOKING_URL = (import.meta.env?.VITE_CONSULT_BOOKING_URL || '').trim();
