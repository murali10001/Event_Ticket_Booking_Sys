import React, { useCallback, useEffect, useState } from 'react';
import { useAuth } from '../../context/AuthContext';
import { cancelBooking, getMyBookings } from '../../services/bookingService';
import { Alert } from '../ui/Alert';
import { Button } from '../ui/Button';

function formatDateTime(isoString) {
  if (!isoString) return 'TBA';
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) return isoString;
  return date.toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' });
}

export function MyBookingsPage() {
  const { token } = useAuth();
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [cancellingId, setCancellingId] = useState(null);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const loadBookings = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await getMyBookings(token);
      setBookings(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.message || 'Failed to load your bookings.');
    } finally {
      setLoading(false);
    }
  }, [token]);

  useEffect(() => {
    loadBookings();
  }, [loadBookings]);

  async function handleCancel(bookingId) {
    setCancellingId(bookingId);
    setError('');
    setNotice('');
    try {
      const updated = await cancelBooking(bookingId, token);
      setBookings((prev) => prev.map((b) => (b.id === bookingId ? updated : b)));
      setNotice(`Booking #${bookingId} has been cancelled.`);
    } catch (err) {
      setError(err.message || 'Failed to cancel booking.');
    } finally {
      setCancellingId(null);
    }
  }

  return (
    <section className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-2xl font-bold text-slate-900">My Bookings</h2>
          <p className="mt-1 text-sm text-slate-600">
            View your ticket reservations and cancel before an event starts.
          </p>
        </div>
        <Button variant="secondary" onClick={loadBookings} disabled={loading}>
          {loading ? 'Refreshing...' : 'Refresh'}
        </Button>
      </div>

      <Alert variant="error">{error}</Alert>
      <Alert variant="success">{notice}</Alert>

      {loading ? (
        <div className="space-y-3">
          {[1, 2].map((i) => (
            <div
              key={i}
              className="h-28 animate-pulse rounded-2xl border border-slate-200 bg-white"
            />
          ))}
        </div>
      ) : bookings.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center">
          <p className="text-base font-semibold text-slate-800">No bookings yet</p>
          <p className="mt-1 text-sm text-slate-500">
            Browse upcoming events to book your first tickets.
          </p>
        </div>
      ) : (
        <div className="space-y-4">
          {bookings.map((booking) => {
            const eventStarted = booking.eventDateTime
              ? new Date(booking.eventDateTime) <= new Date()
              : false;
            const canCancel =
              booking.status === 'CONFIRMED' && !eventStarted;

            return (
              <article
                key={booking.id}
                className="flex flex-col justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:flex-row sm:items-center"
              >
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-mono text-xs text-slate-500">
                      {booking.eventCode}
                    </span>
                    <span
                      className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        booking.status === 'CONFIRMED'
                          ? 'bg-emerald-100 text-emerald-700'
                          : 'bg-slate-200 text-slate-700'
                      }`}
                    >
                      {booking.status}
                    </span>
                  </div>
                  <h3 className="text-lg font-bold text-slate-900">
                    {booking.eventName}
                  </h3>
                  <p className="text-sm text-slate-600">
                    {booking.venue} &middot; {formatDateTime(booking.eventDateTime)}
                  </p>
                  <p className="text-xs text-slate-500">
                    Booked on {formatDateTime(booking.bookedAt)} &middot;{' '}
                    {booking.tickets} ticket(s) &middot; Total:{' '}
                    <span className="font-semibold text-slate-800">
                      ${Number(booking.totalPrice).toFixed(2)}
                    </span>
                  </p>
                </div>

                {canCancel && (
                  <Button
                    variant="secondary"
                    disabled={cancellingId === booking.id}
                    onClick={() => handleCancel(booking.id)}
                  >
                    {cancellingId === booking.id ? 'Cancelling...' : 'Cancel Booking'}
                  </Button>
                )}
              </article>
            );
          })}
        </div>
      )}
    </section>
  );
}
