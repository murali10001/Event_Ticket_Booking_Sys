# Event Ticket Booking System

A full-stack Event Ticket Booking System built with **Spring Boot** (REST API + PostgreSQL/Supabase) and **React + Tailwind CSS** (SPA).

---

## Features

### Authentication & Email Verification
- User registration (`POST /api/auth/register`) with `fullName`, `age`, `phoneNumber`, `email`, and BCrypt-hashed `password`.
- Email verification (`GET` / `POST /api/auth/verify?token=...`) via SMTP before login is permitted.
- JWT authentication (`POST /api/auth/login`) with role-based access control (`USER`, `ADMIN`).

### Events
- **Public browsing & search:** `GET /api/events` (upcoming events) and `GET /api/events/search` (filter by name, venue, category, date range, and price range).
- **Admin management:** `POST /api/events`, `PUT /api/events/{id}`, `DELETE /api/events/{id}`, and `POST /api/events/{id}/add-seats` (enforcing unique `eventCode` and positive whole-number seat counts).

### Bookings
- `POST /api/events/{id}/book`: Books tickets with pessimistic row locking, whole-number validation, past-event protection, and automatic `seatsAvailable` decrement.
- `GET /api/bookings/me`: Lists the authenticated user's bookings.
- `POST /api/bookings/{id}/cancel`: Owner-only cancellation before event start, returning tickets to `seatsAvailable` and preventing double cancellation.

---

## Local Setup & Run Instructions

### Prerequisites
- **Java 21+** and **Maven 3.9+**
- **Node.js 18+** and **npm**
- **Supabase PostgreSQL** database and **SMTP** credentials

### 1. Backend (`backend/`)
1. Copy `backend/.env.example` values into your environment variables:
   - `SUPABASE_DB_URL`, `SUPABASE_DB_USERNAME`, `SUPABASE_DB_PASSWORD`, `JPA_DDL_AUTO=update`
   - `JWT_SECRET`, `JWT_EXPIRATION_MS=86400000`
   - `MAIL_HOST`, `MAIL_PORT=587`, `EMAIL`, `EMAIL_PASS`, `MAIL_FROM`
   - `APP_VERIFICATION_BASE_URL=http://localhost:3000`
   - `CORS_ALLOWED_ORIGINS=http://localhost:3000,http://localhost:5173`
2. Run the backend:
   ```powershell
   mvn -f backend\pom.xml spring-boot:run
   ```
   The API starts on `http://localhost:8081` (or `$PORT` if set).

### 2. Frontend (`front-end/`)
1. Install dependencies and start the dev server:
   ```powershell
   npm --prefix front-end install
   npm --prefix front-end start
   ```
   The React app runs on `http://localhost:3000`.
2. Optional: set `REACT_APP_API_BASE_URL` (defaults to `http://localhost:8081`).

---

## Deployment
- **Backend (Render via Docker):** Uses `backend/Dockerfile` with `PORT` and environment variables from `backend/.env.example`.
- **Frontend (Vercel):** Uses `front-end/vercel.json` for SPA routing and `REACT_APP_API_BASE_URL` pointing to the deployed backend.

---

## Running Tests
- **Backend:** `mvn -f backend\pom.xml test` (`100` tests)
- **Frontend:** `npm --prefix front-end test -- --watchAll=false` (`5` tests) and `npm --prefix front-end run build`

See [TEST_REPORT.md](TEST_REPORT.md) for the recorded test results.

---

## Screenshots

### Upcoming Events Dashboard & Search
![Upcoming Events Dashboard](docs/screenshots/dashboard.png)

### Registration & Authentication
![Registration Form](docs/screenshots/auth.png)

### My Bookings & Cancellation
![My Bookings](docs/screenshots/bookings.png)

### Admin Event Management
![Admin Event Management](docs/screenshots/admin.png)

---

## My AI Usage

### AI Tools Used
- **Google Antigravity (Gemini)** inside VS Code.

### How I Used AI
- **Architecture & Scaffolding:** Used Gemini to structure the Spring Boot layered packages (`auth`, `email`, `event`, `booking`, `security`, `exception`) and the modular React + Tailwind CSS frontend components.
- **TDD & Test Generation:** Generated JUnit 5 / MockMvc / SpringBootTest suites for backend services, controllers, and security rules, as well as React Testing Library integration tests for the frontend.
- **Debugging & Deployment Config:** Used AI to diagnose and fix a Supabase idle-connection reset issue (via HikariCP `max-lifetime` and `keepalive-time`), a React 19 `StrictMode` double-verification bug on email links, CORS configuration, and the Render `Dockerfile` / Vercel `vercel.json` setup.

### Reflection
Using AI accelerated boilerplate, DTO validation, and test coverage across both Spring Boot and React, while keeping business rules (pessimistic locking on bookings, role-based access control, and strict input validation) verified through automated tests and live end-to-end checks.
