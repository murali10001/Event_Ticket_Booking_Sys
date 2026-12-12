import React, { useState } from 'react';
import { Button } from '../ui/Button';

const INITIAL_FILTERS = {
  name: '',
  venue: '',
  category: '',
  minPrice: '',
  maxPrice: '',
  startDate: '',
  endDate: '',
};

const CATEGORIES = ['CONCERT', 'CONFERENCE', 'SPORTS', 'THEATRE'];

export function EventSearchBar({ onSearch, onReset, loading = false }) {
  const [filters, setFilters] = useState(INITIAL_FILTERS);

  function updateField(field, value) {
    setFilters((prev) => ({ ...prev, [field]: value }));
  }

  function handleSubmit(e) {
    e.preventDefault();
    const payload = { ...filters };
    if (payload.startDate && payload.startDate.length === 16) {
      payload.startDate = `${payload.startDate}:00`;
    }
    if (payload.endDate && payload.endDate.length === 16) {
      payload.endDate = `${payload.endDate}:00`;
    }
    onSearch(payload);
  }

  function handleReset() {
    setFilters(INITIAL_FILTERS);
    onReset();
  }

  return (
    <form
      onSubmit={handleSubmit}
      className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm sm:p-5"
    >
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <input
          type="text"
          aria-label="Search by event name"
          placeholder="Event name..."
          value={filters.name}
          onChange={(e) => updateField('name', e.target.value)}
          className="rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
        />
        <input
          type="text"
          aria-label="Search by venue"
          placeholder="Venue..."
          value={filters.venue}
          onChange={(e) => updateField('venue', e.target.value)}
          className="rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
        />
        <select
          aria-label="Filter by category"
          value={filters.category}
          onChange={(e) => updateField('category', e.target.value)}
          className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
        >
          <option value="">All Categories</option>
          {CATEGORIES.map((cat) => (
            <option key={cat} value={cat}>
              {cat}
            </option>
          ))}
        </select>
        <div className="grid grid-cols-2 gap-2">
          <input
            type="number"
            min="0"
            step="0.01"
            aria-label="Min price"
            placeholder="Min $"
            value={filters.minPrice}
            onChange={(e) => updateField('minPrice', e.target.value)}
            className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
          />
          <input
            type="number"
            min="0"
            step="0.01"
            aria-label="Max price"
            placeholder="Max $"
            value={filters.maxPrice}
            onChange={(e) => updateField('maxPrice', e.target.value)}
            className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
          />
        </div>
      </div>

      <div className="mt-3 flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-2 text-xs text-slate-600">
          <label className="flex items-center gap-1.5">
            <span>From</span>
            <input
              type="datetime-local"
              aria-label="Start date"
              value={filters.startDate}
              onChange={(e) => updateField('startDate', e.target.value)}
              className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs focus:border-indigo-500 focus:outline-none"
            />
          </label>
          <label className="flex items-center gap-1.5">
            <span>To</span>
            <input
              type="datetime-local"
              aria-label="End date"
              value={filters.endDate}
              onChange={(e) => updateField('endDate', e.target.value)}
              className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs focus:border-indigo-500 focus:outline-none"
            />
          </label>
        </div>

        <div className="flex items-center gap-2">
          <Button type="button" variant="secondary" onClick={handleReset} disabled={loading}>
            Reset
          </Button>
          <Button type="submit" disabled={loading}>
            Search
          </Button>
        </div>
      </div>
    </form>
  );
}
