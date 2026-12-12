import React from 'react';

function formatDateTime(isoString) {
  if (!isoString) return 'TBA';
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) return isoString;
  return date.toLocaleString(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short',
  });
}

function formatPrice(price) {
  const numeric = Number(price);
  if (Number.isNaN(numeric)) return '$0.00';
  return `$${numeric.toFixed(2)}`;
}

export function EventCard({ event, actions = null }) {
  const isSoldOut = event.seatsAvailable <= 0;

  return (
    <article className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:shadow-md">
      <div>
        <div className="flex items-center justify-between gap-2">
          <span className="rounded-md bg-indigo-50 px-2.5 py-1 text-xs font-semibold uppercase tracking-wide text-indigo-700">
            {event.category}
          </span>
          <span className="font-mono text-xs text-slate-500">
            {event.eventCode}
          </span>
        </div>

        <h3 className="mt-3 text-lg font-bold text-slate-900">{event.name}</h3>

        <dl className="mt-3 space-y-1.5 text-sm text-slate-600">
          <div className="flex items-center justify-between gap-2">
            <dt className="text-slate-500">Venue</dt>
            <dd className="font-medium text-slate-800">{event.venue}</dd>
          </div>
          <div className="flex items-center justify-between gap-2">
            <dt className="text-slate-500">Date & Time</dt>
            <dd className="font-medium text-slate-800">
              {formatDateTime(event.eventDateTime)}
            </dd>
          </div>
        </dl>
      </div>

      <div className="mt-5 border-t border-slate-100 pt-4">
        <div className="flex items-center justify-between">
          <span className="text-xl font-bold text-slate-900">
            {formatPrice(event.ticketPrice)}
          </span>
          <span
            className={`rounded-full px-2.5 py-1 text-xs font-semibold ${
              isSoldOut
                ? 'bg-rose-100 text-rose-700'
                : 'bg-emerald-100 text-emerald-700'
            }`}
          >
            {isSoldOut ? 'Sold Out' : `${event.seatsAvailable} seats left`}
          </span>
        </div>
        {actions && <div className="mt-4">{actions}</div>}
      </div>
    </article>
  );
}
