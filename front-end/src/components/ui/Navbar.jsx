import React from 'react';
import { useAuth } from '../../context/AuthContext';
import { Button } from './Button';

export function Navbar({ activeView, onNavigate }) {
  const { isAuthenticated, email, role, logout } = useAuth();

  return (
    <header className="border-b border-slate-200 bg-white">
      <div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-3.5 sm:px-6">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-9 w-9 items-center justify-center rounded-lg bg-indigo-600 text-sm font-bold text-white">
            ET
          </span>
          <div>
            <h1 className="text-base font-bold text-slate-900">
              Event Ticket Booking
            </h1>
            <p className="text-xs text-slate-500">Live Events & Reservations</p>
          </div>
        </div>

        <nav className="flex items-center gap-2">
          {isAuthenticated ? (
            <>
              <Button
                variant={activeView === 'events' ? 'primary' : 'ghost'}
                onClick={() => onNavigate('events')}
              >
                Upcoming Events
              </Button>
              <div className="hidden items-center gap-2 rounded-lg bg-slate-100 px-3 py-1.5 text-xs text-slate-700 sm:flex">
                <span className="font-medium">{email}</span>
                <span className="rounded bg-indigo-100 px-1.5 py-0.5 font-semibold text-indigo-700">
                  {role}
                </span>
              </div>
              <Button variant="secondary" onClick={logout}>
                Logout
              </Button>
            </>
          ) : (
            <>
              <Button
                variant={activeView === 'login' ? 'primary' : 'ghost'}
                onClick={() => onNavigate('login')}
              >
                Log In
              </Button>
              <Button
                variant={activeView === 'register' ? 'primary' : 'ghost'}
                onClick={() => onNavigate('register')}
              >
                Create Account
              </Button>
              <Button
                variant={activeView === 'verify' ? 'primary' : 'ghost'}
                onClick={() => onNavigate('verify')}
              >
                Verify Email
              </Button>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
