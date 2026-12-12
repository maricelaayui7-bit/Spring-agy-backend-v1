# 3-spring-api (Spring Boot Backend)

API REST desarrollada con **Spring Boot 4.1.0**, **Java 25**, **Spring Security 7.1.0** y **PostgreSQL (Supabase)** para la gestión integral de **Clientes**, **Facturación (Facturas e Ítems)** y **Usuarios**, protegida mediante autenticación **JWT en cookies `HttpOnly`**.

---

## ✨ Características Principales

- 🔐 **Autenticación y Seguridad Stateless con JWT (`HttpOnly` Cookies)**:
  - Inicio de sesión (`POST /api/auth/login`) que emite un JWT firmado con HMAC-SHA256 (`JJWT 0.12.6`) en una cookie `HttpOnly` (`SameSite=Lax`).
  - Cierre de sesión (`POST /api/auth/logout`) y consulta de perfil autenticado (`GET /api/auth/me`).
  - Control de acceso basado en roles (**RBAC**) con `ROLE_USER` y `ROLE_ADMIN`, contraseñas cifradas con **BCrypt** y respuestas JSON estandarizadas (`ErrorResponse`) para errores 401/403.
- 👥 **Gestión de Clientes (`/api/customers`)**:
  - CRUD completo, paginación y búsqueda (`GET /api/customers/page?search=...`), consulta por ID o email y validación de unicidad de correo.
- 🧾 **Sistema de Facturación (`/api/invoices` y `/api/customers/{customerId}/invoices`)**:
  - Gestión de facturas (`Invoice`) con múltiples ítems (`InvoiceItem`), cálculo automático de subtotales y total, estados (`DRAFT`, `PENDING`, `PAID`, `OVERDUE`, `CANCELLED`), paginación, búsqueda y endpoints anidados por cliente.
- 🛡️ **Gestión de Usuarios (`/api/users`)**:
  - Administración completa de cuentas y roles restringida a `ROLE_ADMIN`.
- 🗄️ **Persistencia en PostgreSQL (Supabase)**:
  - Configuración externalizada mediante variables de entorno (`.env`) y datos iniciales idempotentes en `src/main/resources/data.sql`.

---

## 🛠️ Stack Tecnológico

- **Java 25** & **Maven Wrapper** (`./mvnw` / `.\mvnw.cmd`)
- **Spring Boot 4.1.0** (`WebMvc`, `Security`, `Data JPA`, `Validation`, `Actuator`, `DevTools`)
- **JJWT 0.12.6** (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`)
- **PostgreSQL** (`org.postgresql:postgresql` sobre Supabase)
- **Spring Boot Test & Spring Security Test**

---

## ⚙️ Configuración y Ejecución

### 1. Variables de entorno (`.env`)
Crea un archivo `.env` en la raíz de `3-spring-api` (ignorado por Git) con las credenciales de tu base de datos PostgreSQL / Supabase y secreto JWT:

```properties
DB_URL=jdbc:postgresql://<host>:5432/<database>
DB_USERNAME=<usuario>
DB_PASSWORD=<contraseña>
JWT_SECRET=<clave_secreta_base64_o_hex_segura>
```

### 2. Ejecutar la aplicación
```bash
./mvnw spring-boot:run
```
En Windows PowerShell:
```powershell
.\mvnw.cmd spring-boot:run
```
La API quedará disponible en `http://localhost:8080` (y `/actuator/health` para diagnóstico).

### 3. Ejecutar pruebas y empaquetar
```bash
./mvnw test
./mvnw -DskipTests package
```

---

## 🔑 Credenciales Iniciales (`data.sql`)

| Perfil | Email | Contraseña | Roles |
|---|---|---|---|
| **Administrador** | `admin@example.com` | `admin123` | `ROLE_ADMIN`, `ROLE_USER` |
| **Usuario Estándar** | `user@example.com` | `user123` | `ROLE_USER` |

---

## 📡 Resumen de Endpoints REST

| Módulo | Base Path | Lectura (`GET`) | Escritura (`POST`/`PUT`/`DELETE`) |
|---|---|---|---|
| **Autenticación** | `/api/auth` | `/me` (Autenticado) | `/login`, `/logout` (Público) |
| **Clientes** | `/api/customers` | `ROLE_USER`, `ROLE_ADMIN` | `ROLE_ADMIN` |
| **Facturas** | `/api/invoices` | `ROLE_USER`, `ROLE_ADMIN` | `ROLE_ADMIN` |
| **Facturas por Cliente** | `/api/customers/{customerId}/invoices` | `ROLE_USER`, `ROLE_ADMIN` | `ROLE_ADMIN` |
| **Usuarios** | `/api/users` | `ROLE_ADMIN` | `ROLE_ADMIN` |
| **Salud** | `/actuator/health` | Público | — |
