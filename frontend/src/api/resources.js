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

export const pairingsApi = {
  list: (filters) => apiFetch(`/api/pairings${query(filters)}`),
  get: (id) => apiFetch(`/api/pairings/${id}`),
  create: (body) => apiFetch('/api/pairings', { method: 'POST', body: JSON.stringify(body) }),
  update: (id, body) => apiFetch(`/api/pairings/${id}`, { method: 'PATCH', body: JSON.stringify(body) }),
  shareDetails: (id) => apiFetch(`/api/pairings/${id}/share-details`, { method: 'POST' }),
  remove: (id) => apiFetch(`/api/pairings/${id}`, { method: 'DELETE' }),
  byParticipant: (participantId) => apiFetch(`/api/participants/${participantId}/pairings`),
  byEvent: (eventId) => apiFetch(`/api/events/${eventId}/pairings`),
};

export const googleApi = {
  status: () => apiFetch('/api/google/status'),
  // Returns { url } for the browser to visit; the SPA does the navigating.
  connect: () => apiFetch('/api/google/connect', { method: 'POST' }),
  disconnect: () => apiFetch('/api/google/connect', { method: 'DELETE' }),
};

export const mailApi = {
  send: (to, subject, body) =>
    apiFetch('/api/mail/send', {
      method: 'POST',
      body: JSON.stringify({ to, subject, body }),
    }),
};

export const filesApi = {
  list: (filters) => apiFetch(`/api/files${query(filters)}`),
  download: (fileId) => `/api/files/${fileId}/content`,
  remove: (fileId) => apiFetch(`/api/files/${fileId}`, { method: 'DELETE' }),
};

export const smsApi = {
  status: () => apiFetch('/api/sms/status'),
  sendForEvent: (eventId, template) =>
    apiFetch(`/api/events/${eventId}/send-sms`, {
      method: 'POST',
      body: JSON.stringify({ template }),
    }),
};

export const tasksApi = {
  list: (filters) => apiFetch(`/api/tasks${query(filters)}`),
  summary: () => apiFetch('/api/tasks/summary'),
  create: (body) => apiFetch('/api/tasks', { method: 'POST', body: JSON.stringify(body) }),
  update: (id, body) => apiFetch(`/api/tasks/${id}`, { method: 'PATCH', body: JSON.stringify(body) }),
  toggle: (id) => apiFetch(`/api/tasks/${id}/toggle`, { method: 'POST' }),
  remove: (id) => apiFetch(`/api/tasks/${id}`, { method: 'DELETE' }),
  byParticipant: (participantId) => apiFetch(`/api/participants/${participantId}/tasks`),
  byEvent: (eventId) => apiFetch(`/api/events/${eventId}/tasks`),
  byPairing: (pairingId) => apiFetch(`/api/pairings/${pairingId}/tasks`),
};

export const intakeApi = {
  list: (filters) => apiFetch(`/api/intake${query(filters)}`),
  pendingCount: () => apiFetch('/api/intake/pending-count'),
  create: (id, overrides) =>
    apiFetch(`/api/intake/${id}/create`, {
      method: 'POST',
      body: JSON.stringify(overrides || {}),
    }),
  applyTo: (id, participantId) =>
    apiFetch(`/api/intake/${id}/apply/${participantId}`, { method: 'POST' }),
  dismiss: (id) => apiFetch(`/api/intake/${id}/dismiss`, { method: 'POST' }),
};
