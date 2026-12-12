import React, { useCallback, useEffect, useState } from 'react';
import { useAuth } from '../../context/AuthContext';
import {
  addEventSeats,
  createEvent,
  deleteEvent,
  getUpcomingEvents,
  updateEvent,
} from '../../services/eventService';
import { Alert } from '../ui/Alert';
import { Button } from '../ui/Button';
import { InputField } from '../ui/InputField';

const CATEGORIES = ['CONCERT', 'CONFERENCE', 'SPORTS', 'THEATRE'];

const EMPTY_FORM = {
  eventCode: '',
  name: '',
  venue: '',
  category: 'CONCERT',
  eventDateTime: '',
  ticketPrice: '',
  seatsAvailable: '',
};

export function AdminEventsPanel() {
  const { token } = useAuth();
  const [events, setEvents] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [editingId, setEditingId] = useState(null);
  const [seatAdditions, setSeatAdditions] = useState({});
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const loadEvents = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await getUpcomingEvents(token);
      setEvents(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.message || 'Failed to load events.');
    } finally {
      setLoading(false);
    }
  }, [token]);

  useEffect(() => {
    loadEvents();
  }, [loadEvents]);

  function startEdit(evt) {
    setEditingId(evt.id);
    setForm({
      eventCode: evt.eventCode,
      name: evt.name,
      venue: evt.venue,
      category: evt.category,
      eventDateTime: evt.eventDateTime ? evt.eventDateTime.slice(0, 16) : '',
      ticketPrice: String(evt.ticketPrice),
      seatsAvailable: String(evt.seatsAvailable),
    });
    setError('');
    setNotice('');
  }

  function cancelEdit() {
    setEditingId(null);
    setForm(EMPTY_FORM);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setSaving(true);
    setError('');
    setNotice('');

    const payload = {
      eventCode: form.eventCode.trim(),
      name: form.name.trim(),
      venue: form.venue.trim(),
      category: form.category,
      eventDateTime:
        form.eventDateTime.length === 16
          ? `${form.eventDateTime}:00`
          : form.eventDateTime,
      ticketPrice: Number(form.ticketPrice),
      seatsAvailable: Number(form.seatsAvailable),
    };

    try {
      if (editingId) {
        const updated = await updateEvent(editingId, payload, token);
        setEvents((prev) => prev.map((ev) => (ev.id === editingId ? updated : ev)));
        setNotice(`Updated event ${updated.eventCode}.`);
        cancelEdit();
      } else {
        const created = await createEvent(payload, token);
        setEvents((prev) => [...prev, created]);
        setNotice(`Created event ${created.eventCode}.`);
        setForm(EMPTY_FORM);
      }
    } catch (err) {
      setError(err.message || 'Failed to save event.');
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete(id) {
    setError('');
    setNotice('');
    try {
      await deleteEvent(id, token);
      setEvents((prev) => prev.filter((ev) => ev.id !== id));
      if (editingId === id) cancelEdit();
      setNotice(`Deleted event #${id}.`);
    } catch (err) {
      setError(err.message || 'Failed to delete event.');
    }
  }

  async function handleAddSeats(id) {
    const seats = Number(seatAdditions[id]);
    setError('');
    setNotice('');
    try {
      const updated = await addEventSeats(id, seats, token);
      setEvents((prev) => prev.map((ev) => (ev.id === id ? updated : ev)));
      setSeatAdditions((prev) => ({ ...prev, [id]: '' }));
      setNotice(
        `Added ${seats} seat(s) to ${updated.eventCode}. Available: ${updated.seatsAvailable}.`
      );
    } catch (err) {
      setError(err.message || 'Failed to add seats.');
    }
  }

  return (
    <section className="space-y-6">
      <div>
        <h2 className="text-2xl font-bold text-slate-900">Admin Event Management</h2>
        <p className="mt-1 text-sm text-slate-600">
          Create, update, delete events, and add seat capacity.
        </p>
      </div>

      <Alert variant="error">{error}</Alert>
      <Alert variant="success">{notice}</Alert>

      <form
        onSubmit={handleSubmit}
        className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm space-y-4"
      >
        <h3 className="text-lg font-bold text-slate-900">
          {editingId ? `Edit Event #${editingId}` : 'Create New Event'}
        </h3>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <InputField
            id="admin-event-code"
            label="Event Code"
            value={form.eventCode}
            onChange={(e) => setForm({ ...form, eventCode: e.target.value })}
            placeholder="EVT-500"
            required
          />
          <InputField
            id="admin-event-name"
            label="Event Name"
            value={form.name}
            onChange={(e) => setForm({ ...form, name: e.target.value })}
            placeholder="Tech Summit"
            required
          />
          <InputField
            id="admin-event-venue"
            label="Venue"
            value={form.venue}
            onChange={(e) => setForm({ ...form, venue: e.target.value })}
            placeholder="Grand Hall"
            required
          />

          <div className="space-y-1.5">
            <label
              htmlFor="admin-event-category"
              className="block text-sm font-medium text-slate-700"
            >
              Category
            </label>
            <select
              id="admin-event-category"
              value={form.category}
              onChange={(e) => setForm({ ...form, category: e.target.value })}
              className="w-full rounded-lg border border-slate-300 bg-white px-3.5 py-2.5 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
            >
              {CATEGORIES.map((cat) => (
                <option key={cat} value={cat}>
                  {cat}
                </option>
              ))}
            </select>
          </div>

          <InputField
            id="admin-event-datetime"
            label="Date & Time"
            type="datetime-local"
            value={form.eventDateTime}
            onChange={(e) => setForm({ ...form, eventDateTime: e.target.value })}
            required
          />

          <div className="grid grid-cols-2 gap-3">
            <InputField
              id="admin-event-price"
              label="Ticket Price ($)"
              type="number"
              value={form.ticketPrice}
              onChange={(e) => setForm({ ...form, ticketPrice: e.target.value })}
              placeholder="49.99"
              required
            />
            <InputField
              id="admin-event-seats"
              label="Seats"
              type="number"
              value={form.seatsAvailable}
              onChange={(e) => setForm({ ...form, seatsAvailable: e.target.value })}
              placeholder="100"
              required
            />
          </div>
        </div>

        <div className="flex items-center gap-2">
          <Button type="submit" disabled={saving}>
            {saving
              ? 'Saving...'
              : editingId
                ? 'Update Event'
                : 'Create Event'}
          </Button>
          {editingId && (
            <Button type="button" variant="secondary" onClick={cancelEdit}>
              Cancel Edit
            </Button>
          )}
        </div>
      </form>

      <div className="space-y-3">
        <h3 className="text-lg font-bold text-slate-900">Scheduled Events</h3>
        {loading ? (
          <p className="text-sm text-slate-500">Loading events...</p>
        ) : events.length === 0 ? (
          <p className="text-sm text-slate-500">No upcoming events to manage.</p>
        ) : (
          events.map((evt) => (
            <div
              key={evt.id}
              className="flex flex-col justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm lg:flex-row lg:items-center"
            >
              <div>
                <p className="font-mono text-xs text-slate-500">
                  {evt.eventCode} &middot; {evt.category}
                </p>
                <p className="font-bold text-slate-900">{evt.name}</p>
                <p className="text-sm text-slate-600">
                  {evt.venue} &middot; ${Number(evt.ticketPrice).toFixed(2)} &middot;{' '}
                  {evt.seatsAvailable} seats available
                </p>
              </div>

              <div className="flex flex-wrap items-center gap-2">
                <input
                  type="number"
                  min={1}
                  aria-label={`Add seats for ${evt.eventCode}`}
                  placeholder="+Seats"
                  value={seatAdditions[evt.id] || ''}
                  onChange={(e) =>
                    setSeatAdditions((prev) => ({
                      ...prev,
                      [evt.id]: e.target.value,
                    }))
                  }
                  className="w-24 rounded-lg border border-slate-300 px-2.5 py-2 text-sm"
                />
                <Button
                  variant="secondary"
                  onClick={() => handleAddSeats(evt.id)}
                  disabled={!seatAdditions[evt.id] || Number(seatAdditions[evt.id]) < 1}
                >
                  Add Seats
                </Button>
                <Button variant="secondary" onClick={() => startEdit(evt)}>
                  Edit
                </Button>
                <Button variant="ghost" onClick={() => handleDelete(evt.id)}>
                  Delete
                </Button>
              </div>
            </div>
          ))
        )}
      </div>
    </section>
  );
}
