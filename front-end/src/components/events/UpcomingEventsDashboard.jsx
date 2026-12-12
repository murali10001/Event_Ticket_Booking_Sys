import React, { useCallback, useEffect, useState } from 'react';
import { useAuth } from '../../context/AuthContext';
import { getUpcomingEvents, searchEvents } from '../../services/eventService';
import { bookTickets } from '../../services/bookingService';
import { Alert } from '../ui/Alert';
import { Button } from '../ui/Button';
import { EventCard } from './EventCard';
import { EventSearchBar } from './EventSearchBar';

function BookControl({ event, isAuthenticated, onRequireLogin, onBook }) {
  const [tickets, setTickets] = useState(1);
  const [booking, setBooking] = useState(false);

  const isPast = event.eventDateTime ? new Date(event.eventDateTime) <= new Date() : false;
  const isSoldOut = event.seatsAvailable <= 0;
  const disabled = isSoldOut || isPast || booking;

  if (!isAuthenticated) {
    return (
      <Button
        variant="secondary"
        className="w-full"
        disabled={isSoldOut || isPast}
        onClick={onRequireLogin}
      >
        {isSoldOut ? 'Sold Out' : isPast ? 'Event Started' : 'Sign in to Book'}
      </Button>
    );
  }

  async function handleBookClick() {
    setBooking(true);
    try {
      await onBook(event.id, tickets);
    } finally {
      setBooking(false);
    }
  }

  return (
    <div className="flex items-center gap-2">
      <input
        type="number"
        min={1}
        max={Math.max(1, event.seatsAvailable)}
        aria-label={`Tickets for ${event.name}`}
        value={tickets}
        disabled={disabled}
        onChange={(e) => setTickets(Math.max(1, Number(e.target.value) || 1))}
        className="w-20 rounded-lg border border-slate-300 px-2.5 py-2 text-sm focus:border-indigo-500 focus:outline-none"
      />
      <Button
        type="button"
        className="flex-1"
        disabled={disabled}
        onClick={handleBookClick}
      >
        {isSoldOut
          ? 'Sold Out'
          : isPast
            ? 'Event Started'
            : booking
              ? 'Booking...'
              : 'Book'}
      </Button>
    </div>
  );
}

export function UpcomingEventsDashboard({ onRequireLogin }) {
  const { token, isAuthenticated } = useAuth();
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const loadEvents = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await getUpcomingEvents(token);
      setEvents(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.message || 'Failed to load upcoming events.');
    } finally {
      setLoading(false);
    }
  }, [token]);

  useEffect(() => {
    loadEvents();
  }, [loadEvents]);

  async function handleSearch(filters) {
    setLoading(true);
    setError('');
    setNotice('');
    try {
      const data = await searchEvents(filters, token);
      setEvents(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.message || 'Failed to search events.');
    } finally {
      setLoading(false);
    }
  }

  async function handleBook(eventId, tickets) {
    setError('');
    setNotice('');
    try {
      const booking = await bookTickets(eventId, tickets, token);
      setNotice(
        `Confirmed ${booking.tickets} ticket(s) for ${booking.eventName} (Total: $${Number(
          booking.totalPrice
        ).toFixed(2)}).`
      );
      setEvents((prev) =>
        prev.map((ev) =>
          ev.id === eventId
            ? { ...ev, seatsAvailable: Math.max(0, ev.seatsAvailable - tickets) }
            : ev
        )
      );
    } catch (err) {
      setError(err.message || 'Failed to book tickets.');
    }
  }

  return (
    <section className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold text-slate-900">Upcoming Events</h2>
          <p className="mt-1 text-sm text-slate-600">
            Browse, search, and book tickets for upcoming events.
          </p>
        </div>
        <Button variant="secondary" onClick={loadEvents} disabled={loading}>
          {loading ? 'Refreshing...' : 'Refresh'}
        </Button>
      </div>

      <EventSearchBar onSearch={handleSearch} onReset={loadEvents} loading={loading} />

      <Alert variant="error">{error}</Alert>
      <Alert variant="success">{notice}</Alert>

      {loading ? (
        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {[1, 2, 3].map((item) => (
            <div
              key={item}
              className="h-52 animate-pulse rounded-2xl border border-slate-200 bg-white p-5"
            />
          ))}
        </div>
      ) : events.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center">
          <p className="text-base font-semibold text-slate-800">
            No upcoming events found
          </p>
          <p className="mt-1 text-sm text-slate-500">
            Try adjusting your search filters or check back later.
          </p>
        </div>
      ) : (
        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {events.map((evt) => (
            <EventCard
              key={evt.id}
              event={evt}
              actions={
                <BookControl
                  event={evt}
                  isAuthenticated={isAuthenticated}
                  onRequireLogin={onRequireLogin}
                  onBook={handleBook}
                />
              }
            />
          ))}
        </div>
      )}
    </section>
  );
}
