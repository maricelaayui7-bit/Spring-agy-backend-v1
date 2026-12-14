# 3-Spring-API - Project Context

## Overview
Spring Boot REST API for Customer, Invoice (Billing), and User management with Spring Security and JWT in HttpOnly cookies, following layered architecture and clean code best practices.

## Tech Stack & Versions
- **Java**: 25
- **Spring Boot**: 4.1.0 (WebMvc, Security, Data JPA, Validation, Actuator, DevTools)
- **Security & JWT**: Spring Security 7.1.0 + JJWT 0.12.6 with HttpOnly Cookies (`JWT_COOKIE_SECURE`, `JWT_COOKIE_SAME_SITE`, default `Lax`), `Bearer` header fallback, configurable CORS (`CORS_ALLOWED_ORIGINS`), & BCrypt
- **Database**: PostgreSQL on Supabase (configured via `.env` / `.env.example` -> `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, Hikari max pool size 5)
- **Container & Deployment**: Multi-stage `Dockerfile` (`eclipse-temurin:25-jdk` -> `eclipse-temurin:25-jre`, non-root user `spring`, configurable `PORT` defaulting to `8080`) and `.dockerignore`
- **Initial Data**: `src/main/resources/data.sql` with 10 sample customers and initial users (`admin@example.com` / `admin123`, `user@example.com` / `user123`)
- **Build Tool**: Maven Wrapper (`./mvnw` / `.\mvnw.cmd`)
- **Remote Repository**: `Spring-agy-backend-v1` (`main` branch)

## Base Package
`com.andres.course.agy.springboot.springapi.app`

## Layered Architecture
- `models`:
  - `Customer`: (`@Table(name = "customers")`, unique email, audit timestamps).
  - `Invoice`: (`@Table(name = "invoices")`, `@ManyToOne` `Customer`, unique `invoiceNumber`, `total`, `InvoiceStatus`, `issuedAt`, `dueAt`, `@OneToMany` `items` with `CascadeType.ALL` & `orphanRemoval`, `recalculateTotal()`, audit timestamps).
  - `InvoiceItem`: (`@Table(name = "invoice_items")`, `@ManyToOne` `Invoice`, `description`, `quantity`, `unitPrice`).
  - `InvoiceStatus`: enum (`DRAFT`, `PENDING`, `PAID`, `OVERDUE`, `CANCELLED`).
  - `User`: (`@Table(name = "users")`, unique email, BCrypt password, `@ElementCollection` roles `ROLE_USER`, `ROLE_ADMIN`, audit timestamps).
- `repositories`:
  - `CustomerRepository`: (`JpaRepository<Customer, Long>`, `findByEmail`, search/pagination support).
  - `InvoiceRepository`: (`JpaRepository<Invoice, Long>`, queries by `invoiceNumber`, `customerId`, and paged search).
  - `UserRepository`: (`JpaRepository<User, Long>`, `findByEmail`, `existsByEmail`).
- `dto`:
  - `CustomerDto`: (Java `record` with Jakarta validation annotations).
  - `InvoiceDto`: (Java `record` with `id`, `customerId`, read-only `customerName`, `invoiceNumber`, `description`, read-only `total`, `status`, `issuedAt`, `dueAt`, `@NotEmpty @Valid List<InvoiceItemDto> items`).
  - `InvoiceItemDto`: (Java `record` with `id`, `description`, `quantity` >= 1, `unitPrice` >= 0.00, read-only `lineTotal`).
  - `UserDto`: (Java `record`, `password` marked as `@JsonProperty(access = Access.WRITE_ONLY)` to prevent exposure).
  - `LoginRequest`: (Java `record` with `email`, `password`).
  - `AuthResponse`: (Java `record` with `message`, `user`).
- `mappers`:
  - `CustomerMapper`: (`@Component`, explicit entity <-> DTO bidirectional mapping).
  - `InvoiceMapper`: (`@Component`, explicit `Invoice` / `InvoiceItem` <-> `InvoiceDto` / `InvoiceItemDto` mapping).
  - `UserMapper`: (`@Component`, explicit User <-> UserDto bidirectional mapping).
- `services`:
  - `CustomerService` interface & `CustomerServiceImpl` (business logic, search/pagination, and email uniqueness validation).
  - `InvoiceService` interface & `InvoiceServiceImpl` (invoice CRUD, customer-scoped creation, paged search, invoice number uniqueness, total recalculation).
  - `UserService` interface & `UserServiceImpl` (user CRUD, BCrypt password encoding, email uniqueness).
- `security`:
  - `JwtService`: token generation, signature validation (HMAC-SHA256), claims and username extraction.
  - `JwtCookieUtil`: creation of `HttpOnly` cookies with configurable `jwt.cookie-name`, `jwt.cookie-secure`, `jwt.cookie-same-site` (`Lax` default), and `jwt.expiration`, token extraction from cookies or `Authorization: Bearer` header, cleanup on logout.
  - `UserDetailsServiceImpl`: loads user by email into Spring Security `UserDetails`.
  - `JwtAuthenticationFilter`: `OncePerRequestFilter` extracting JWT from HttpOnly cookie (or `Bearer` header) and populating `SecurityContextHolder`.
  - `CustomAuthenticationEntryPoint` & `CustomAccessDeniedHandler`: standard JSON error responses (`ErrorResponse`) for 401 and 403.
  - `SecurityConfig`: stateless security filter chain, CORS (`cors.allowed-origins` with credentials), routes permissions (`/api/auth/**`, `/actuator/**`, `/api/customers/**`, `/api/invoices/**`, `/api/users/**`), BCrypt password encoder, authentication manager.
- `controllers`:
  - `CustomerController`: (`@RestController` exposing `/api/customers`, protected).
  - `InvoiceController`: (`@RestController` exposing `/api/invoices`, protected).
  - `CustomerInvoiceController`: (`@RestController` exposing `/api/customers/{customerId}/invoices`, protected).
  - `UserController`: (`@RestController` exposing `/api/users`).
  - `AuthController`: (`@RestController` exposing `/api/auth` login, logout, me).
- `exceptions`: Custom exceptions and centralized error handling:
  - `CustomerNotFoundException`, `InvoiceNotFoundException` & `UserNotFoundException` (HTTP 404)
  - `EmailAlreadyExistsException`, `EmailNotFoundException` & `InvoiceNumberAlreadyExistsException` (HTTP 400)
  - `BadCredentialsException` (HTTP 401)
  - `ErrorResponse` (Record: timestamp, status, error, message, path)
  - `GlobalExceptionHandler` (`@RestControllerAdvice` for exceptions, `IllegalArgumentException`, validation `@Valid`, and integrity errors).

## REST API Endpoints
### Authentication (`/api/auth`)
| Method | Endpoint | Description | Status Codes | Auth |
|---|---|---|---|---|
| `POST` | `/api/auth/login` | Authenticate credentials and emit `HttpOnly` cookie with JWT | 200, 401 | Public |
| `POST` | `/api/auth/logout` | Clear `HttpOnly` cookie | 200 | Public |
| `GET` | `/api/auth/me` | Get current authenticated user profile | 200, 401 | Authenticated |

### Users (`/api/users`)
| Method | Endpoint | Description | Status Codes | Auth / Roles |
|---|---|---|---|---|
| `GET` | `/api/users` | List all users | 200, 401, 403 | `ROLE_ADMIN` |
| `GET` | `/api/users/{id}` | Get user by ID | 200, 401, 403, 404 | `ROLE_ADMIN` |
| `POST` | `/api/users` | Create new user (`@Valid`) | 201, 400, 401, 403 | `ROLE_ADMIN` |
| `PUT` | `/api/users/{id}` | Update user (`@Valid`) | 200, 400, 401, 403, 404 | `ROLE_ADMIN` |
| `DELETE` | `/api/users/{id}` | Delete user by ID | 204, 401, 403, 404 | `ROLE_ADMIN` |

### Customers (`/api/customers`)
| Method | Endpoint | Description | Status Codes | Auth / Roles |
|---|---|---|---|---|
| `GET` | `/api/customers` | List all customers (unpaged) | 200, 401, 403 | `ROLE_USER`, `ROLE_ADMIN` |
| `GET` | `/api/customers/page` | List customers with pagination (`page`, `size`, `sort`, optional `search`) | 200, 401, 403 | `ROLE_USER`, `ROLE_ADMIN` |
| `GET` | `/api/customers/{id}` | Get customer by ID | 200, 401, 403, 404 | `ROLE_USER`, `ROLE_ADMIN` |
| `GET` | `/api/customers/email/{email}` | Get customer by Email | 200, 400, 401, 403 | `ROLE_USER`, `ROLE_ADMIN` |
| `POST` | `/api/customers` | Create customer (`@Valid`) | 201, 400, 401, 403 | `ROLE_ADMIN` |
| `PUT` | `/api/customers/{id}` | Update customer (`@Valid`) | 200, 400, 401, 403, 404 | `ROLE_ADMIN` |
| `DELETE` | `/api/customers/{id}` | Delete customer by ID | 200, 401, 403, 404 | `ROLE_ADMIN` |

### Invoices (`/api/invoices` & `/api/customers/{customerId}/invoices`)
| Method | Endpoint | Description | Status Codes | Auth / Roles |
|---|---|---|---|---|
| `GET` | `/api/invoices` | List all invoices (unpaged) | 200, 401, 403 | `ROLE_USER`, `ROLE_ADMIN` |
| `GET` | `/api/invoices/page` | List invoices with pagination (`page`, `size`, `sort`, optional `search`) | 200, 401, 403 | `ROLE_USER`, `ROLE_ADMIN` |
| `GET` | `/api/invoices/{id}` | Get invoice by ID | 200, 401, 403, 404 | `ROLE_USER`, `ROLE_ADMIN` |
| `GET` | `/api/invoices/number/{invoiceNumber}` | Get invoice by invoice number | 200, 401, 403, 404 | `ROLE_USER`, `ROLE_ADMIN` |
| `GET` | `/api/invoices/customer/{customerId}` | List invoices for a customer | 200, 401, 403 | `ROLE_USER`, `ROLE_ADMIN` |
| `POST` | `/api/invoices` | Create invoice with items (`@Valid`) | 201, 400, 401, 403 | `ROLE_ADMIN` |
| `PUT` | `/api/invoices/{id}` | Update invoice and items (`@Valid`) | 200, 400, 401, 403, 404 | `ROLE_ADMIN` |
| `DELETE` | `/api/invoices/{id}` | Delete invoice by ID | 200, 401, 403, 404 | `ROLE_ADMIN` |
| `GET` | `/api/customers/{customerId}/invoices` | List invoices scoped to customer | 200, 401, 403 | `ROLE_USER`, `ROLE_ADMIN` |
| `GET` | `/api/customers/{customerId}/invoices/{invoiceId}` | Get customer invoice by ID | 200, 401, 403, 404 | `ROLE_USER`, `ROLE_ADMIN` |
| `POST` | `/api/customers/{customerId}/invoices` | Create invoice for customer (`@Valid`) | 201, 400, 401, 403 | `ROLE_ADMIN` |
| `PUT` | `/api/customers/{customerId}/invoices/{invoiceId}` | Update customer invoice (`@Valid`) | 200, 400, 401, 403, 404 | `ROLE_ADMIN` |
| `DELETE` | `/api/customers/{customerId}/invoices/{invoiceId}` | Delete customer invoice | 200, 401, 403, 404 | `ROLE_ADMIN` |

## Key Commands
- **Run app**: `./mvnw spring-boot:run`
- **Run tests**: `./mvnw test`
- **Package**: `./mvnw -DskipTests package`
