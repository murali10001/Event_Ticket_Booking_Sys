import React from 'react';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import App from './App';
import * as authService from './services/authService';
import * as eventService from './services/eventService';
import * as bookingService from './services/bookingService';

jest.mock('./services/authService');
jest.mock('./services/eventService');
jest.mock('./services/bookingService');

const UPCOMING_EVENT = {
  id: 1,
  eventCode: 'EVT-101',
  name: 'Summer Jazz Night',
  venue: 'Blue Note Hall',
  category: 'CONCERT',
  eventDateTime: '2027-07-15T20:00:00',
  ticketPrice: 75.0,
  seatsAvailable: 120,
};

describe('Event Ticket Booking Frontend', () => {
  beforeEach(() => {
    localStorage.clear();
    jest.clearAllMocks();
    window.history.pushState({}, '', '/');
    eventService.getUpcomingEvents.mockResolvedValue([UPCOMING_EVENT]);
  });

  test('displays upcoming events publicly without requiring login', async () => {
    render(<App />);

    expect(await screen.findByText('Summer Jazz Night')).toBeInTheDocument();
    expect(screen.getByText('EVT-101')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Log In to book/i })).toBeInTheDocument();
  });

  test('registers user with personal details and shows verification prompt', async () => {
    authService.registerUser.mockResolvedValue({
      message: 'Registration successful. Please verify your email before logging in.',
    });

    render(<App />);
    await screen.findByText('Summer Jazz Night');

    userEvent.click(screen.getByRole('button', { name: /create account/i }));
    userEvent.type(screen.getByLabelText(/full name/i), 'Alice Smith');
    userEvent.type(screen.getByLabelText(/age/i), '25');
    userEvent.type(screen.getByLabelText(/phone number/i), '+1-555-0123');
    userEvent.type(screen.getByLabelText(/email address/i), 'alice@example.com');
    userEvent.type(screen.getByLabelText(/password/i), 'Secret123!');
    userEvent.click(screen.getByRole('button', { name: /^register$/i }));

    await waitFor(() => {
      expect(authService.registerUser).toHaveBeenCalledWith({
        email: 'alice@example.com',
        password: 'Secret123!',
        fullName: 'Alice Smith',
        age: 25,
        phoneNumber: '+1-555-0123',
      });
    });

    expect(
      await screen.findByText(/please verify your email before logging in/i)
    ).toBeInTheDocument();
  });

  test('logged-in user can search, book tickets, view and cancel bookings', async () => {
    authService.loginUser.mockResolvedValue({
      token: 'jwt-user-123',
      tokenType: 'Bearer',
      email: 'alice@example.com',
      fullName: 'Alice Smith',
      role: 'USER',
    });
    eventService.searchEvents.mockResolvedValue([UPCOMING_EVENT]);
    bookingService.bookTickets.mockResolvedValue({
      id: 10,
      eventId: 1,
      eventCode: 'EVT-101',
      eventName: 'Summer Jazz Night',
      venue: 'Blue Note Hall',
      eventDateTime: '2027-07-15T20:00:00',
      tickets: 2,
      totalPrice: 150.0,
      bookedAt: '2026-12-12T10:00:00',
      status: 'CONFIRMED',
    });
    bookingService.getMyBookings.mockResolvedValue([
      {
        id: 10,
        eventId: 1,
        eventCode: 'EVT-101',
        eventName: 'Summer Jazz Night',
        venue: 'Blue Note Hall',
        eventDateTime: '2027-07-15T20:00:00',
        tickets: 2,
        totalPrice: 150.0,
        bookedAt: '2026-12-12T10:00:00',
        status: 'CONFIRMED',
      },
    ]);
    bookingService.cancelBooking.mockResolvedValue({
      id: 10,
      eventId: 1,
      eventCode: 'EVT-101',
      eventName: 'Summer Jazz Night',
      venue: 'Blue Note Hall',
      eventDateTime: '2027-07-15T20:00:00',
      tickets: 2,
      totalPrice: 150.0,
      bookedAt: '2026-12-12T10:00:00',
      status: 'CANCELLED',
    });

    render(<App />);
    await screen.findByText('Summer Jazz Night');

    userEvent.click(screen.getByRole('button', { name: /^Log In$/i }));
    userEvent.type(screen.getByLabelText(/email address/i), 'alice@example.com');
    userEvent.type(screen.getByLabelText(/password/i), 'Secret123!');
    userEvent.click(
      screen
        .getAllByRole('button', { name: /^log in$/i })
        .find((b) => b.type === 'submit')
    );

    expect(await screen.findByText('Alice Smith')).toBeInTheDocument();

    userEvent.type(screen.getByLabelText(/search by event name/i), 'Jazz');
    userEvent.click(screen.getByRole('button', { name: /^search$/i }));
    await waitFor(() => {
      expect(eventService.searchEvents).toHaveBeenCalled();
    });

    const ticketInput = screen.getByLabelText(/tickets for summer jazz night/i);
    userEvent.clear(ticketInput);
    userEvent.type(ticketInput, '2');
    userEvent.click(screen.getByRole('button', { name: /^book$/i }));

    expect(await screen.findByText(/confirmed 2 ticket/i)).toBeInTheDocument();

    userEvent.click(screen.getByRole('button', { name: /my bookings/i }));
    expect(await screen.findByText('CONFIRMED')).toBeInTheDocument();

    userEvent.click(screen.getByRole('button', { name: /cancel booking/i }));
    expect(await screen.findByText('CANCELLED')).toBeInTheDocument();
  });

  test('admin user can access Admin panel and create event', async () => {
    authService.loginUser.mockResolvedValue({
      token: 'jwt-admin-123',
      tokenType: 'Bearer',
      email: 'admin@example.com',
      fullName: 'Admin User',
      role: 'ADMIN',
    });
    eventService.createEvent.mockResolvedValue({
      id: 2,
      eventCode: 'EVT-202',
      name: 'Tech Summit',
      venue: 'Convention Center',
      category: 'CONFERENCE',
      eventDateTime: '2027-08-20T09:00:00',
      ticketPrice: 199.0,
      seatsAvailable: 300,
    });

    render(<App />);
    await screen.findByText('Summer Jazz Night');

    userEvent.click(screen.getByRole('button', { name: /^Log In$/i }));
    userEvent.type(screen.getByLabelText(/email address/i), 'admin@example.com');
    userEvent.type(screen.getByLabelText(/password/i), 'AdminPass123!');
    userEvent.click(
      screen
        .getAllByRole('button', { name: /^log in$/i })
        .find((b) => b.type === 'submit')
    );

    const adminNav = await screen.findByRole('button', { name: /^admin$/i });
    userEvent.click(adminNav);

    userEvent.type(screen.getByLabelText(/event code/i), 'EVT-202');
    userEvent.type(screen.getByLabelText(/event name/i), 'Tech Summit');
    userEvent.type(screen.getByLabelText(/^venue$/i), 'Convention Center');
    userEvent.type(screen.getByLabelText(/date & time/i), '2027-08-20T09:00');
    userEvent.type(screen.getByLabelText(/ticket price/i), '199');
    userEvent.type(screen.getByLabelText(/^seats$/i), '300');
    userEvent.click(screen.getByRole('button', { name: /create event/i }));

    expect(await screen.findByText(/created event evt-202/i)).toBeInTheDocument();
  });

  test('verifies email automatically when /api/auth/verify?token=... is opened (even in StrictMode)', async () => {
    window.history.pushState({}, '', '/api/auth/verify?token=verify-abc-123');
    authService.verifyEmail.mockResolvedValue({
      message: 'Email verified successfully. You can now log in.',
    });

    render(
      <React.StrictMode>
        <App />
      </React.StrictMode>
    );

    await waitFor(() => {
      expect(authService.verifyEmail).toHaveBeenCalledTimes(1);
      expect(authService.verifyEmail).toHaveBeenCalledWith('verify-abc-123');
    });

    expect(
      await screen.findByText(/successfully account created & verified/i)
    ).toBeInTheDocument();
  });
});
