import React, { createContext, useCallback, useContext, useMemo, useState } from 'react';
import { STORAGE_KEYS } from '../config/env';

const AuthContext = createContext(null);

function readStoredAuth() {
  try {
    const raw = localStorage.getItem(STORAGE_KEYS.AUTH);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    return parsed?.token ? parsed : null;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(() => readStoredAuth());

  const saveAuth = useCallback((authResponse) => {
    const session = {
      token: authResponse.token,
      tokenType: authResponse.tokenType || 'Bearer',
      email: authResponse.email,
      fullName: authResponse.fullName || '',
      role: authResponse.role,
    };
    localStorage.setItem(STORAGE_KEYS.AUTH, JSON.stringify(session));
    setAuth(session);
  }, []);

  const logout = useCallback(() => {
    localStorage.removeItem(STORAGE_KEYS.AUTH);
    setAuth(null);
  }, []);

  const value = useMemo(
    () => ({
      auth,
      token: auth?.token || null,
      email: auth?.email || null,
      fullName: auth?.fullName || null,
      role: auth?.role || null,
      isAuthenticated: Boolean(auth?.token),
      isAdmin: auth?.role === 'ADMIN',
      saveAuth,
      logout,
    }),
    [auth, saveAuth, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return ctx;
}
