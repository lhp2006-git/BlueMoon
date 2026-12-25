export const ENV = {
  API_BASE_URL: (import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080').replace(/\/+$/, ''),
  APP_NAME: import.meta.env.VITE_APP_NAME ?? 'BlueMoon Apartment Management',
} as const;
