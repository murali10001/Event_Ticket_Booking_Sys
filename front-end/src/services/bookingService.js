import { apiRequest } from './apiClient';

export function bookTickets(eventId, tickets, token) {
  return apiRequest(`/api/events/${eventId}/book`, {
    method: 'POST',
    body: { tickets: Number(tickets) },
    token,
  });
}

export function getMyBookings(token) {
  return apiRequest('/api/bookings/me', {
    method: 'GET',
    token,
  });
}

export function cancelBooking(bookingId, token) {
  return apiRequest(`/api/bookings/${bookingId}/cancel`, {
    method: 'POST',
    token,
  });
}
