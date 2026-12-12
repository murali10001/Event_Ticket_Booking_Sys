import { apiRequest } from './apiClient';

export function getUpcomingEvents(token) {
  return apiRequest('/api/events', {
    method: 'GET',
    token,
  });
}

export function searchEvents(filters = {}, token) {
  const params = new URLSearchParams();
  Object.entries(filters).forEach(([key, value]) => {
    if (value !== undefined && value !== null && String(value).trim() !== '') {
      params.set(key, String(value).trim());
    }
  });
  const query = params.toString();
  const path = query ? `/api/events/search?${query}` : '/api/events/search';
  return apiRequest(path, {
    method: 'GET',
    token,
  });
}

export function createEvent(payload, token) {
  return apiRequest('/api/events', {
    method: 'POST',
    body: payload,
    token,
  });
}

export function updateEvent(id, payload, token) {
  return apiRequest(`/api/events/${id}`, {
    method: 'PUT',
    body: payload,
    token,
  });
}

export function deleteEvent(id, token) {
  return apiRequest(`/api/events/${id}`, {
    method: 'DELETE',
    token,
  });
}

export function addEventSeats(id, seats, token) {
  return apiRequest(`/api/events/${id}/add-seats`, {
    method: 'POST',
    body: { seats: Number(seats) },
    token,
  });
}
