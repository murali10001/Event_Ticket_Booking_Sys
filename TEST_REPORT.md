# Test Report

## Summary
- **Backend (`mvn -f backend\pom.xml test`):** **100 tests run, 0 failures, 0 errors, 0 skipped**
- **Frontend (`npm --prefix front-end test -- --watchAll=false`):** **5 tests run, 5 passed, 0 failed**
- **Frontend Production Build (`npm --prefix front-end run build`):** **Compiled successfully**

---

## Backend Test Suites (`backend/target/surefire-reports`)
| Test Suite | Scope | Status |
|---|---|---|
| `AuthAndSecurityIntegrationTest` | Registration, email verification, unverified login block, JWT login, 401/403 RBAC, public event endpoints, CORS preflight | Passed |
| `AuthServiceTest` | User registration, password hashing, email verification, login validation | Passed |
| `JwtServiceTest` | JWT token generation and claim validation | Passed |
| `SmtpEmailServiceTest` | Verification email construction and SMTP delivery | Passed |
| `EventControllerTest` | Admin event CRUD and add-seats endpoints | Passed |
| `EventControllerSecurityTest` | `@PreAuthorize("hasRole('ADMIN')")` enforcement | Passed |
| `EventServiceTest` | Event creation, unique `eventCode`, updates, deletes, seat addition | Passed |
| `EventMapperTest` | DTO-to-entity mapping and event code normalization | Passed |
| `UserEventBrowseControllerTest` | Public `GET /api/events` and `GET /api/events/search` | Passed |
| `UserEventBrowseServiceTest` | Upcoming events ordering and search specification/range validation | Passed |
| `BookingControllerTest` | `POST /api/events/{id}/book`, `GET /api/bookings/me`, `POST /api/bookings/{id}/cancel` | Passed |
| `BookingServiceTest` | Seat decrement, past-event/overbooking guards, ownership & pre-start cancellation | Passed |
| `GlobalExceptionHandlerTest` | Standardized JSON error responses (400, 401, 403, 404, 409) | Passed |
| `BackendApplicationTests` | Spring Boot context load | Passed |

---

## Frontend Test Suite (`front-end/src/App.test.js`)
- `displays upcoming events publicly without requiring login` — **Passed**
- `registers user with personal details and shows verification prompt` — **Passed**
- `logged-in user can search, book tickets, view and cancel bookings` — **Passed**
- `admin user can access Admin panel and create event` — **Passed**
- `verifies email automatically when /api/auth/verify?token=... is opened (even in StrictMode)` — **Passed**
