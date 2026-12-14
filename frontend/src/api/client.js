// src/api/client.js
//
// Single place that talks to the backend.
//
// Note the default host is localhost, not 127.0.0.1: the dev server runs on
// localhost:3000, and localhost / 127.0.0.1 are different sites as far as
// SameSite cookies are concerned, so mixing them silently drops the session.

// Unset means local development, where the API is on another port.
// Set but empty means the API is served from this same origin, which is how
// it runs behind one domain in production - and that also makes the session
// cookie same-site, so none of the cross-origin cookie rules apply.
const CONFIGURED_BASE = process.env.REACT_APP_API_BASE;
const API_BASE = (CONFIGURED_BASE === undefined ? 'http://localhost:8080' : CONFIGURED_BASE)
  .replace(/\/+$/, '');

const UNSAFE_METHODS = new Set(['POST', 'PUT', 'PATCH', 'DELETE']);

export class ApiError extends Error {
  constructor(status, body) {
    super(body || `Request failed with status ${status}`);
    this.name = 'ApiError';
    this.status = status;
  }
}

function readCookie(name) {
  const match = document.cookie.match(new RegExp('(^|;\\s*)' + name + '=([^;]*)'));
  return match ? decodeURIComponent(match[2]) : null;
}

/** Makes the backend issue the XSRF-TOKEN cookie before a state changing call. */
export async function primeCsrf() {
  await fetch(`${API_BASE}/api/auth/csrf`, { credentials: 'include' });
}

async function send(path, options, method, retryOnCsrfFailure) {
  const headers = new Headers(options.headers || {});

  if (options.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  if (UNSAFE_METHODS.has(method)) {
    let token = readCookie('XSRF-TOKEN');
    if (!token) {
      await primeCsrf();
      token = readCookie('XSRF-TOKEN');
    }
    if (token) {
      headers.set('X-XSRF-TOKEN', token);
    }
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    method,
    headers,
    credentials: 'include', // send and accept the session cookie
  });

  // Signing in rotates the CSRF token, so a token read before that point is
  // stale and comes back as 403. Re-prime once and try again before giving up.
  if (response.status === 403 && retryOnCsrfFailure && UNSAFE_METHODS.has(method)) {
    await primeCsrf();
    return send(path, options, method, false);
  }

  return response;
}

export async function apiFetch(path, options = {}) {
  const method = (options.method || 'GET').toUpperCase();
  const response = await send(path, options, method, true);

  if (!response.ok) {
    let body = '';
    try {
      body = await response.text();
    } catch (err) {
      /* body is optional */
    }
    throw new ApiError(response.status, body);
  }

  if (response.status === 204) return null;

  const contentType = response.headers.get('Content-Type') || '';
  return contentType.includes('application/json') ? response.json() : response.text();
}
