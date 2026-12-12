import React, { useEffect, useState } from 'react';
import { verifyEmail } from '../../services/authService';
import { Alert } from '../ui/Alert';
import { Button } from '../ui/Button';
import { InputField } from '../ui/InputField';

export function VerifyEmailPanel({ initialToken = '', onSwitchToLogin }) {
  const [token, setToken] = useState(initialToken);
  const [error, setError] = useState('');
  const [successMessage, setSuccessMessage] = useState('');
  const [verifying, setVerifying] = useState(false);

  useEffect(() => {
    if (!initialToken) return;

    let active = true;
    async function runVerification() {
      setVerifying(true);
      setError('');
      setSuccessMessage('');
      try {
        const res = await verifyEmail(initialToken);
        if (active) {
          setSuccessMessage(
            res?.message || 'Email verified successfully. You can now log in.'
          );
        }
      } catch (err) {
        if (active) {
          setError(err.message || 'Verification failed.');
        }
      } finally {
        if (active) {
          setVerifying(false);
        }
      }
    }

    runVerification();
    return () => {
      active = false;
    };
  }, [initialToken]);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    setSuccessMessage('');
    setVerifying(true);

    try {
      const res = await verifyEmail(token.trim());
      setSuccessMessage(
        res?.message || 'Email verified successfully. You can now log in.'
      );
    } catch (err) {
      setError(err.message || 'Invalid or expired verification token.');
    } finally {
      setVerifying(false);
    }
  }

  return (
    <section className="mx-auto w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
      <div className="mb-6">
        <h2 className="text-2xl font-bold text-slate-900">Verify Email</h2>
        <p className="mt-1 text-sm text-slate-600">
          Confirm your email address using the token from your verification email.
        </p>
      </div>

      <form onSubmit={handleSubmit} className="space-y-4">
        {verifying && (
          <Alert variant="info">Verifying your account, please wait...</Alert>
        )}
        {error && (
          <Alert variant="error">
            <p className="font-bold">Verification Failed</p>
            <p className="mt-0.5 font-normal">{error}</p>
          </Alert>
        )}
        {successMessage && (
          <Alert variant="success">
            <p className="font-bold">Successfully account created &amp; verified!</p>
            <p className="mt-0.5 font-normal">{successMessage}</p>
          </Alert>
        )}

        <InputField
          id="verify-token"
          label="Verification Token"
          value={token}
          onChange={(e) => setToken(e.target.value)}
          placeholder="Paste token from email"
          required
        />

        <Button type="submit" disabled={verifying} className="w-full">
          {verifying ? 'Verifying...' : 'Verify Email'}
        </Button>
      </form>

      <div className="mt-6 border-t border-slate-100 pt-4 text-center text-sm text-slate-600">
        {successMessage ? (
          <Button type="button" onClick={onSwitchToLogin} className="w-full">
            Go to Sign In
          </Button>
        ) : (
          <button
            type="button"
            onClick={onSwitchToLogin}
            className="font-semibold text-indigo-600 hover:text-indigo-500"
          >
            Back to Sign In
          </button>
        )}
      </div>
    </section>
  );
}
