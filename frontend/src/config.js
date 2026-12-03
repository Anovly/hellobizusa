// Where the Spring Boot API lives. Empty = same origin (local dev uses the Vite proxy).
export const API_BASE = (import.meta.env?.VITE_API_BASE || '').replace(/\/+$/, '');
