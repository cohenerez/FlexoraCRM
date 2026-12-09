// src/api/resources.js
import { apiFetch } from './client';

const query = (params) => {
  const search = new URLSearchParams();
  Object.entries(params || {}).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      search.append(key, value);
    }
  });
  const string = search.toString();
  return string ? `?${string}` : '';
};

export const participantsApi = {
  search: (filters) => apiFetch(`/api/participants${query(filters)}`),
  get: (id) => apiFetch(`/api/participants/${id}`),
  create: (body) => apiFetch('/api/participants', { method: 'POST', body: JSON.stringify(body) }),
  update: (id, body) => apiFetch(`/api/participants/${id}`, { method: 'PATCH', body: JSON.stringify(body) }),
  remove: (id) => apiFetch(`/api/participants/${id}`, { method: 'DELETE' }),
  candidates: (id, filters) => apiFetch(`/api/participants/${id}/candidates${query(filters)}`),
  invitations: (id) => apiFetch(`/api/participants/${id}/invitations`),
  met: (id) => apiFetch(`/api/participants/${id}/met`),
};

export const eventsApi = {
  list: () => apiFetch('/api/events'),
  get: (id) => apiFetch(`/api/events/${id}`),
  create: (body) => apiFetch('/api/events', { method: 'POST', body: JSON.stringify(body) }),
  update: (id, body) => apiFetch(`/api/events/${id}`, { method: 'PATCH', body: JSON.stringify(body) }),
  remove: (id) => apiFetch(`/api/events/${id}`, { method: 'DELETE' }),
  invitations: (id) => apiFetch(`/api/events/${id}/invitations`),
  metPairs: (id) => apiFetch(`/api/events/${id}/met-pairs`),
  candidates: (id, filters) => apiFetch(`/api/events/${id}/candidates${query(filters)}`),
  invite: (id, participantIds, channel) =>
    apiFetch(`/api/events/${id}/invitations`, {
      method: 'POST',
      body: JSON.stringify({ participantIds, channel }),
    }),
};

export const invitationsApi = {
  setStatus: (id, status) => apiFetch(`/api/invitations/${id}?status=${status}`, { method: 'PATCH' }),
  remove: (id) => apiFetch(`/api/invitations/${id}`, { method: 'DELETE' }),
};
