import React, { useEffect, useState } from 'react';
import { AuthProvider, useAuth } from './context/AuthContext';
import { Navbar } from './components/ui/Navbar';
import { LoginForm } from './components/auth/LoginForm';
import { RegisterForm } from './components/auth/RegisterForm';
import { VerifyEmailPanel } from './components/auth/VerifyEmailPanel';
import { UpcomingEventsDashboard } from './components/events/UpcomingEventsDashboard';

function getInitialTokenFromUrl() {
  const params = new URLSearchParams(window.location.search);
  return params.get('token') || '';
}

function AppShell() {
  const { isAuthenticated } = useAuth();
  const [verificationToken] = useState(() => getInitialTokenFromUrl());
  const [view, setView] = useState(() => {
    if (getInitialTokenFromUrl()) return 'verify';
    return isAuthenticated ? 'events' : 'login';
  });

  useEffect(() => {
    if (isAuthenticated && (view === 'login' || view === 'register')) {
      setView('events');
    } else if (!isAuthenticated && view === 'events') {
      setView('login');
    }
  }, [isAuthenticated, view]);

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <Navbar activeView={view} onNavigate={setView} />
      <main className="mx-auto max-w-6xl px-4 py-8 sm:px-6">
        {isAuthenticated ? (
          <UpcomingEventsDashboard />
        ) : view === 'register' ? (
          <RegisterForm
            onSwitchToLogin={() => setView('login')}
            onSwitchToVerify={() => setView('verify')}
          />
        ) : view === 'verify' ? (
          <VerifyEmailPanel
            initialToken={verificationToken}
            onSwitchToLogin={() => setView('login')}
          />
        ) : (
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
