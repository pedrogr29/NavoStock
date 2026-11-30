// Cliente de la API: envía el token CSRF y devuelve { ok, status, data }.
function readCookie(name) {
  const match = document.cookie.split('; ').find((item) => item.startsWith(name + '='));
  return match ? decodeURIComponent(match.split('=')[1]) : null;
}

export async function apiRequest(path, options = {}) {
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  const csrfToken = readCookie('XSRF-TOKEN');
  if (csrfToken) {
    headers['X-XSRF-TOKEN'] = csrfToken;
  }
  const response = await fetch(path, { credentials: 'same-origin', ...options, headers });
  const text = await response.text();
  const data = text ? JSON.parse(text) : null;
  return { ok: response.ok, status: response.status, data };
}

export function formatMoney(value) {
  return Number(value).toLocaleString('es-MX', { style: 'currency', currency: 'MXN' });
}
