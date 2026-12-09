# 3-Spring-API - Project Context

## Overview
Spring Boot REST API for Customer and User management with Spring Security and JWT in HttpOnly cookies, following layered architecture and clean code best practices.

## Tech Stack & Versions
- **Java**: 25
- **Spring Boot**: 4.1.0 (WebMvc, Security, Data JPA, Validation, Actuator, DevTools)
- **Security & JWT**: Spring Security 7.1.0 + JJWT 0.12.6 with HttpOnly Cookies (`SameSite=Lax`) & BCrypt
- **Database**: PostgreSQL on Supabase (configured via `.env` -> `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`)
- **Initial Data**: `src/main/resources/data.sql` with 10 sample customers and initial users (`admin@example.com` / `admin123`, `user@example.com` / `user123`)
- **Build Tool**: Maven Wrapper (`./mvnw` / `.\mvnw.cmd`)

## Base Package
`com.andres.course.agy.springboot.springapi.app`

## Layered Architecture
- `models`:
  - `Customer`: (`@Table(name = "customers")`, unique email, audit timestamps).
  - `User`: (`@Table(name = "users")`, unique email, BCrypt password, `@ElementCollection` roles `ROLE_USER`, `ROLE_ADMIN`, audit timestamps).
- `repositories`:
  - `CustomerRepository`: (`JpaRepository<Customer, Long>`, `findByEmail`).
  - `UserRepository`: (`JpaRepository<User, Long>`, `findByEmail`, `existsByEmail`).
- `dto`:
  - `CustomerDto`: (Java `record` with Jakarta validation annotations).
  - `UserDto`: (Java `record`, `password` marked as `@JsonProperty(access = Access.WRITE_ONLY)` to prevent exposure).
  - `LoginRequest`: (Java `record` with `email`, `password`).
  - `AuthResponse`: (Java `record` with `message`, `user`).
- `mappers`:
  - `CustomerMapper`: (`@Component`, explicit entity <-> DTO bidirectional mapping).
  - `UserMapper`: (`@Component`, explicit User <-> UserDto bidirectional mapping).
- `services`:
  - `CustomerService` interface & `CustomerServiceImpl` (business logic and email uniqueness validation).
  - `UserService` interface & `UserServiceImpl` (user CRUD, BCrypt password encoding, email uniqueness).
- `security`:
  - `JwtService`: token generation, signature validation (HMAC-SHA256), claims and username extraction.
  - `JwtCookieUtil`: creation of `HttpOnly` and `SameSite=Lax` cookies, token extraction from cookies/headers, cleanup on logout.
  - `UserDetailsServiceImpl`: loads user by email into Spring Security `UserDetails`.
  - `JwtAuthenticationFilter`: `OncePerRequestFilter` extracting JWT from HttpOnly cookie and populating `SecurityContextHolder`.
  - `CustomAuthenticationEntryPoint` & `CustomAccessDeniedHandler`: standard JSON error responses (`ErrorResponse`) for 401 and 403.
  - `SecurityConfig`: stateless security filter chain, routes permissions, BCrypt password encoder, authentication manager.
- `controllers`:
  - `CustomerController`: (`@RestController` exposing `/api/customers`, protected).
  - `UserController`: (`@RestController` exposing `/api/users`).
  - `AuthController`: (`@RestController` exposing `/api/auth` login, logout, me).
- `exceptions`: Custom exceptions and centralized error handling:
  - `CustomerNotFoundException` & `UserNotFoundException` (HTTP 404)
  - `EmailAlreadyExistsException` & `EmailNotFoundException` (HTTP 400)
  - `BadCredentialsException` (HTTP 401)
  - `ErrorResponse` (Record: timestamp, status, error, message, path)
  - `GlobalExceptionHandler` (`@RestControllerAdvice` for exceptions, validation `@Valid`, and integrity errors).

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
| `GET` | `/api/customers/page` | List customers with pagination (`page`, `size`, `sort`) | 200, 401, 403 | `ROLE_USER`, `ROLE_ADMIN` |
| `GET` | `/api/customers/{id}` | Get customer by ID | 200, 401, 403, 404 | `ROLE_USER`, `ROLE_ADMIN` |
| `GET` | `/api/customers/email/{email}` | Get customer by Email | 200, 400, 401, 403 | `ROLE_USER`, `ROLE_ADMIN` |
| `POST` | `/api/customers` | Create customer (`@Valid`) | 201, 400, 401, 403 | `ROLE_ADMIN` |
| `PUT` | `/api/customers/{id}` | Update customer (`@Valid`) | 200, 400, 401, 403, 404 | `ROLE_ADMIN` |
| `DELETE` | `/api/customers/{id}` | Delete customer by ID | 200, 401, 403, 404 | `ROLE_ADMIN` |

## Key Commands
- **Run app**: `./mvnw spring-boot:run`
- **Run tests**: `./mvnw test`
- **Package**: `./mvnw -DskipTests package`
