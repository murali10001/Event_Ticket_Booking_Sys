import React, { useState } from 'react';
import { registerUser } from '../../services/authService';
import { Alert } from '../ui/Alert';
import { Button } from '../ui/Button';
import { InputField } from '../ui/InputField';

export function RegisterForm({ onSwitchToLogin, onSwitchToVerify }) {
  const [fullName, setFullName] = useState('');
  const [age, setAge] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [successMessage, setSuccessMessage] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError('');
    setSuccessMessage('');
    setSubmitting(true);

    try {
      const response = await registerUser({
        email: email.trim(),
        password,
        fullName: fullName.trim(),
        age: Number(age),
        phoneNumber: phoneNumber.trim(),
      });
      setSuccessMessage(
        response?.message ||
          'Registration successful. Please verify your email before logging in.'
      );
      setPassword('');
    } catch (err) {
      setError(err.message || 'Registration failed. Please check your details.');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="mx-auto w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
      <div className="mb-6">
        <h2 className="text-2xl font-bold text-slate-900">Create Account</h2>
        <p className="mt-1 text-sm text-slate-600">
          Enter your details to register and receive a verification email.
        </p>
      </div>

      <form onSubmit={handleSubmit} className="space-y-4">
        <Alert variant="error">{error}</Alert>
        <Alert variant="success">{successMessage}</Alert>

        <InputField
          id="register-full-name"
          label="Full Name"
          value={fullName}
          onChange={(e) => setFullName(e.target.value)}
          placeholder="Jane Doe"
          autoComplete="name"
          required
        />

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <InputField
            id="register-age"
            label="Age"
            type="number"
            value={age}
            onChange={(e) => setAge(e.target.value)}
            placeholder="24"
            required
          />

          <InputField
            id="register-phone"
            label="Phone Number"
            type="tel"
            value={phoneNumber}
            onChange={(e) => setPhoneNumber(e.target.value)}
            placeholder="+1 555 0199"
            autoComplete="tel"
            required
          />
        </div>

        <InputField
          id="register-email"
          label="Email Address"
          type="email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          placeholder="you@example.com"
          autoComplete="email"
          required
        />

        <InputField
          id="register-password"
          label="Password"
          type="password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          placeholder="Minimum 8 characters"
          autoComplete="new-password"
          minLength={8}
          helperText="Must be between 8 and 100 characters."
          required
        />

        <Button type="submit" disabled={submitting} className="w-full">
          {submitting ? 'Creating Account...' : 'Register'}
        </Button>
      </form>

      <div className="mt-6 flex flex-col gap-2 border-t border-slate-100 pt-4 text-center text-sm text-slate-600">
        {successMessage && (
          <button
            type="button"
            onClick={onSwitchToVerify}
            className="font-semibold text-indigo-600 hover:text-indigo-500"
          >
            Enter verification token manually
          </button>
        )}
        <p>
          Already verified?{' '}
          <button
            type="button"
            onClick={onSwitchToLogin}
            className="font-semibold text-indigo-600 hover:text-indigo-500"
          >
            Sign in
          </button>
        </p>
      </div>
    </section>
  );
}
