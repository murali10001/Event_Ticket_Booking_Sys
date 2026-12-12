import React, { useState } from 'react';
import { loginUser } from '../../services/authService';
import { useAuth } from '../../context/AuthContext';
import { Alert } from '../ui/Alert';
import { Button } from '../ui/Button';
import { InputField } from '../ui/InputField';

export function LoginForm({ onSwitchToRegister, onSwitchToVerify, onSuccess }) {
  const { saveAuth } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    setSubmitting(true);

    try {
      const response = await loginUser({ email: email.trim(), password });
      saveAuth(response);
      onSuccess?.();
    } catch (err) {
      setError(err.message || 'Unable to Log In. Please try again.');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="mx-auto w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
      <div className="mb-6">
        <h2 className="text-2xl font-bold text-slate-900">Log In</h2>
        <p className="mt-1 text-sm text-slate-600">
          Access upcoming events with your verified account.
        </p>
      </div>

      <form onSubmit={handleSubmit} className="space-y-4">
        <Alert variant="error">{error}</Alert>

        <InputField
          id="login-email"
          label="Email Address"
          type="email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          placeholder="you@example.com"
          autoComplete="email"
          required
        />

        <InputField
          id="login-password"
          label="Password"
          type="password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          placeholder="Enter your password"
          autoComplete="current-password"
          required
        />

        <Button type="submit" disabled={submitting} className="w-full">
          {submitting ? 'Signing In...' : 'Log In'}
        </Button>
      </form>

      <div className="mt-6 flex flex-col gap-2 border-t border-slate-100 pt-4 text-center text-sm text-slate-600">
        <p>
          New here?{' '}
          <button
            type="button"
            onClick={onSwitchToRegister}
            className="font-semibold text-indigo-600 hover:text-indigo-500"
          >
            Create an account
          </button>
        </p>
        <p>
          Have a verification token?{' '}
          <button
            type="button"
            onClick={onSwitchToVerify}
            className="font-semibold text-indigo-600 hover:text-indigo-500"
          >
            Verify email
          </button>
        </p>
      </div>
    </section>
  );
}
