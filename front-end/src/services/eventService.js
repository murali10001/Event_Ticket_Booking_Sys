import { apiRequest } from './apiClient';

export function getUpcomingEvents(token) {
  return apiRequest('/api/events', {
    method: 'GET',
    token,
  });
}
