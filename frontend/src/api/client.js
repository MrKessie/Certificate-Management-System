// Thin wrapper around fetch for the Spring Boot API.
// - Sends the session cookie and the CSRF token (Spring keeps it in the XSRF-TOKEN cookie).
// - Marks requests as XHR, so the server answers 401 instead of redirecting to the login page.
// - Throws ApiError with the server's message for any non-2xx response.

export class ApiError extends Error {
  constructor(message, status, data) {
    super(message);
    this.status = status;
    this.data = data;
  }
}

function csrfToken() {
  const match = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
  return match ? decodeURIComponent(match[1]) : null;
}

export async function request(url, { method = 'GET', body, json, headers = {}, raw = false } = {}) {
  const finalHeaders = { 'X-Requested-With': 'XMLHttpRequest', ...headers };
  if (method !== 'GET') {
    // Signing out clears the CSRF cookie; any GET gets a new one, so fetch it before the first change
    if (!csrfToken()) await fetch('/info/user-info', { headers: { 'X-Requested-With': 'XMLHttpRequest' }, credentials: 'same-origin' }).catch(() => {});
    const token = csrfToken();
    if (token) finalHeaders['X-XSRF-TOKEN'] = token;
  }

  let payload = body;
  if (json !== undefined) {
    finalHeaders['Content-Type'] = 'application/json';
    payload = JSON.stringify(json);
  }

  const response = await fetch(url, { method, headers: finalHeaders, body: payload, credentials: 'same-origin' });

  if (response.status === 401 && url !== '/perform_login') {
    window.dispatchEvent(new Event('cms:unauthorized'));
  }

  if (raw) {
    if (!response.ok) throw new ApiError(`Request failed (${response.status})`, response.status);
    return response;
  }

  const type = response.headers.get('content-type') || '';
  const data = type.includes('application/json')
    ? await response.json().catch(() => null)
    : await response.text();

  if (response.status === 403 && data?.mustChangePassword) {
    window.dispatchEvent(new Event('cms:must-change-password'));
  }

  if (!response.ok) {
    const message = typeof data === 'string' && data.trim()
      ? data
      : data?.message || data?.error || defaultMessage(response.status);
    throw new ApiError(message, response.status, data);
  }
  return data;
}

function defaultMessage(status) {
  if (status === 401) return 'Your session has expired. Please sign in again.';
  if (status === 403) return 'You do not have permission to do that.';
  if (status === 404) return 'Not found.';
  return `Request failed (${status}).`;
}

// Helpers for the common shapes used by the API
export const get = (url) => request(url);
export const del = (url) => request(url, { method: 'DELETE' });
export const putJson = (url, json) => request(url, { method: 'PUT', json });

/** POST multipart/form-data built from a plain object (File values are sent as files). */
export function postForm(url, fields) {
  const form = new FormData();
  Object.entries(fields).forEach(([key, value]) => {
    if (value !== undefined && value !== null) form.append(key, value);
  });
  return request(url, { method: 'POST', body: form });
}
