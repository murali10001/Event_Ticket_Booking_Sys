import React from 'react';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import App from './App';
import * as authService from './services/authService';
import * as eventService from './services/eventService';

jest.mock('./services/authService');
jest.mock('./services/eventService');

describe('Part 1: Auth & Upcoming Events Dashboard', () => {
  beforeEach(() => {
    localStorage.clear();
    jest.clearAllMocks();
    window.history.pushState({}, '', '/');
  });

  test('allows user to register and shows email verification prompt', async () => {
    authService.registerUser.mockResolvedValue({
      message: 'Registration successful. Please verify your email before logging in.',
    });

    render(<App />);

    userEvent.click(screen.getByRole('button', { name: /create account|register/i }));
    userEvent.type(screen.getByLabelText(/email/i), 'alice@example.com');
    userEvent.type(screen.getByLabelText(/password/i), 'Secret123!');
    userEvent.click(screen.getByRole('button', { name: /^register$/i }));

    await waitFor(() => {
      expect(authService.registerUser).toHaveBeenCalledWith({
        email: 'alice@example.com',
        password: 'Secret123!',
      });
    });

    expect(
      await screen.findByText(/please verify your email before logging in/i)
    ).toBeInTheDocument();
  });

  test('displays error when login fails (e.g. unverified email)', async () => {
    authService.loginUser.mockRejectedValue(
      new Error('Email is not verified. Please verify your email before logging in.')
    );

    render(<App />);

    userEvent.type(screen.getByLabelText(/email/i), 'alice@example.com');
    userEvent.type(screen.getByLabelText(/password/i), 'Secret123!');
    const signInButtons = screen.getAllByRole('button', { name: /^Log In$/i });
    userEvent.click(signInButtons.find((btn) => btn.type === 'submit'));

    expect(
      await screen.findByText(/email is not verified/i)
    ).toBeInTheDocument();
  });

  test('logs in and displays upcoming events on the dashboard', async () => {
    authService.loginUser.mockResolvedValue({
      token: 'jwt-token-123',
      tokenType: 'Bearer',
      email: 'alice@example.com',
      role: 'USER',
    });
    eventService.getUpcomingEvents.mockResolvedValue([
      {
        id: 1,
        eventCode: 'EVT-101',
        name: 'Summer Jazz Night',
        venue: 'Blue Note Hall',
        category: 'CONCERT',
        eventDateTime: '2027-07-15T20:00:00',
        ticketPrice: 75.0,
        seatsAvailable: 120,
      },
    ]);

    render(<App />);

    userEvent.type(screen.getByLabelText(/email/i), 'alice@example.com');
    userEvent.type(screen.getByLabelText(/password/i), 'Secret123!');
    const signInButtons = screen.getAllByRole('button', { name: /^Log In$/i });
    userEvent.click(signInButtons.find((btn) => btn.type === 'submit'));

    await waitFor(() => {
      expect(eventService.getUpcomingEvents).toHaveBeenCalledWith('jwt-token-123');
    });

    expect(await screen.findByText('Summer Jazz Night')).toBeInTheDocument();
    expect(screen.getByText('EVT-101')).toBeInTheDocument();
    expect(screen.getByText(/Blue Note Hall/i)).toBeInTheDocument();
    expect(screen.getByText(/120 seats left/i)).toBeInTheDocument();

    userEvent.click(screen.getByRole('button', { name: /logout/i }));
    expect(screen.getByRole('heading', { name: /Log In/i })).toBeInTheDocument();
  });

  test('verifies email automatically when /api/auth/verify?token=... is opened', async () => {
    window.history.pushState({}, '', '/api/auth/verify?token=verify-abc-123');
    authService.verifyEmail.mockResolvedValue({
      message: 'Email verified successfully. You can now log in.',
    });

    render(<App />);

    await waitFor(() => {
      expect(authService.verifyEmail).toHaveBeenCalledWith('verify-abc-123');
    });

    expect(
      await screen.findByText(/successfully account created & verified/i)
    ).toBeInTheDocument();
  });

  test('shows Verification Failed when token verification fails', async () => {
    window.history.pushState({}, '', '/api/auth/verify?token=bad-token');
    authService.verifyEmail.mockRejectedValue(
      new Error('Invalid verification token')
    );

    render(<App />);

    expect(await screen.findByText(/verification failed/i)).toBeInTheDocument();
    expect(screen.getByText(/invalid verification token/i)).toBeInTheDocument();
  });
});
