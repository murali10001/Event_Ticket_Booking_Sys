import React, { useEffect, useState } from 'react';
import { AuthProvider, useAuth } from './context/AuthContext';
import { Navbar } from './components/ui/Navbar';
import { LoginForm } from './components/auth/LoginForm';
import { RegisterForm } from './components/auth/RegisterForm';
import { VerifyEmailPanel } from './components/auth/VerifyEmailPanel';
import { UpcomingEventsDashboard } from './components/events/UpcomingEventsDashboard';
import { MyBookingsPage } from './components/bookings/MyBookingsPage';
import { AdminEventsPanel } from './components/admin/AdminEventsPanel';

function getInitialTokenFromUrl() {
  const params = new URLSearchParams(window.location.search);
  return params.get('token') || '';
}

function AppShell() {
  const { isAuthenticated, isAdmin } = useAuth();
  const [verificationToken] = useState(() => getInitialTokenFromUrl());
  const [view, setView] = useState(() =>
    getInitialTokenFromUrl() ? 'verify' : 'events'
  );

  useEffect(() => {
    if (isAuthenticated && (view === 'login' || view === 'register')) {
      setView('events');
    } else if (!isAuthenticated && (view === 'bookings' || view === 'admin')) {
      setView('events');
    } else if (view === 'admin' && !isAdmin) {
      setView('events');
    }
  }, [isAuthenticated, isAdmin, view]);

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <Navbar activeView={view} onNavigate={setView} />
      <main className="mx-auto max-w-6xl px-4 py-8 sm:px-6">
        {view === 'events' && (
          <UpcomingEventsDashboard onRequireLogin={() => setView('login')} />
        )}
        {view === 'bookings' && isAuthenticated && <MyBookingsPage />}
        {view === 'admin' && isAuthenticated && isAdmin && <AdminEventsPanel />}
        {view === 'register' && !isAuthenticated && (
          <RegisterForm
            onSwitchToLogin={() => setView('login')}
            onSwitchToVerify={() => setView('verify')}
          />
        )}
        {view === 'verify' && (
          <VerifyEmailPanel
            initialToken={verificationToken}
            onSwitchToLogin={() => {
              window.history.replaceState({}, '', '/');
              setView('login');
            }}
          />
        )}
        {view === 'login' && !isAuthenticated && (
          <LoginForm
            onSwitchToRegister={() => setView('register')}
            onSwitchToVerify={() => setView('verify')}
            onSuccess={() => setView('events')}
          />
        )}
      </main>
    </div>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <AppShell />
    </AuthProvider>
  );
}
