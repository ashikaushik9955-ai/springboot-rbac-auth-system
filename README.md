# Spring Boot JWT RBAC Authentication System

A secure Role-Based Authentication & Authorization system built using **Spring Boot**, **Spring Security**, **JWT Authentication**, and **PostgreSQL**.

This project demonstrates secure login, JWT access + refresh token generation, multi-role-based access control (RBAC), and an admin-controlled teacher approval workflow.

**Live Demo:** [https://springboot-rbac-auth-system.onrender.com](https://springboot-rbac-auth-system.onrender.com)

## Features

* User Registration with **multiple roles** (Student, Teacher, or both — "Learn and Earn" policy)
* Secure Login using JWT Authentication
* **Access Token + Refresh Token** pattern (short-lived access tokens, long-lived refresh tokens)
* Role-Based Authorization (RBAC) with multi-role support per user
* BCrypt Password Encryption
* Admin Dashboard Access
* Student Dashboard Access
* Teacher Dashboard Access
* Teacher Approval Workflow (Admin-controlled) — teacher access is granted only after admin approval, even for users who registered with multiple roles
* Protected APIs using JWT Filter with access/refresh token type validation
* Stateless Authentication using Spring Security
* Secrets (JWT signing key, DB credentials) managed via **environment variables**, never hardcoded
* Swagger API Documentation
* Dockerized deployment

## Tech Stack

* Java 21
* Spring Boot
* Spring Security
* JWT (JSON Web Token)
* Spring Data JPA
* Hibernate
* PostgreSQL
* Maven
* Swagger OpenAPI
* Git & GitHub
* Docker
* Deployed on Render

API Documentation: Swagger UI

## Project Workflow

### 1. User Registration

Users can register with one or more roles at once:

* STUDENT
* TEACHER
* Both STUDENT and TEACHER together

Rules:
* Students-only registration is verified automatically.
* Any registration that includes TEACHER (alone or combined with STUDENT) requires admin approval before teacher-level access is granted.
* ADMIN role can never be self-assigned during registration — it is only created via internal seeding or promoted by an existing admin.

### 2. Login Authentication

After successful login:
* An **access token** (short-lived, 15 minutes) and a **refresh token** (long-lived, 7 days) are issued
* Email and the user's current *approved* roles are stored inside the access token claims
* Login always succeeds on correct credentials — role-specific access is controlled at the token level, not the login step. For example, a Student+Teacher user can log in and use Student features immediately, even while their Teacher approval is still pending.
* Refresh tokens are stored server-side, enabling future revocation (e.g. on ban or role change)

### 3. Refreshing an Access Token

When an access token expires, the client can use the refresh token to get a new one without re-entering credentials:

```
POST /auth/refresh-token
```

This also means that once an admin approves a pending teacher, the user's *next* refreshed access token will automatically include the Teacher role — no re-login required.

### 4. Authorization

Role-based authorization is implemented, with support for users holding multiple roles simultaneously:
* STUDENT → Student Dashboard
* TEACHER → Teacher Dashboard (only if approved)
* ADMIN → Admin Dashboard

Unauthorized access is restricted using Spring Security.

### 5. Teacher Approval Workflow

Teacher-role access remains inactive until approved by the Admin, regardless of whether the user also holds the Student role.

Admin can approve teachers using:
```
PUT /auth/admin/approve-teacher/{id}
```

## API Endpoints

### Authentication APIs
```
POST /auth/register
POST /auth/login
POST /auth/refresh-token
```

### Role-Based APIs
```
GET /auth/student
GET /auth/teacher
GET /auth/admin
```

### Admin APIs
```
PUT /auth/admin/approve-teacher/{id}
GET /auth/admin/list-users
```

## Local Setup

### 1. Clone the repository
```bash
git clone https://github.com/ashikaushik9955-ai/springboot-rbac-auth-system.git
cd springboot-rbac-auth-system
```

### 2. Configure PostgreSQL database

This project uses PostgreSQL. You'll need a running PostgreSQL instance (local or hosted, e.g. Render).

### 3. Set environment variables

Secrets are never hardcoded — they're read from environment variables at runtime:

```bash
export JWT_SECRET=your-random-secret-here
export SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/<dbname>?sslmode=require
export SPRING_DATASOURCE_USERNAME=your_db_username
export SPRING_DATASOURCE_PASSWORD=your_db_password
```

(On Windows PowerShell, use `$env:VAR_NAME = "value"` instead, or set these permanently via System Environment Variables.)

### 4. Run the project
```bash
mvn spring-boot:run
```

On first run, `RoleSeeder` automatically creates the base roles (`ROLE_STUDENT`, `ROLE_TEACHER`, `ROLE_ADMIN`) and a default admin account.

---

## Docker Setup

### 1. Build Docker image
```bash
docker build -t springboot-rbac-auth .
```

### 2. Run Docker container
```bash
docker run -d -p 8080:8080 \
  -e JWT_SECRET=your-random-secret-here \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/<dbname>?sslmode=require \
  -e SPRING_DATASOURCE_USERNAME=your_db_username \
  -e SPRING_DATASOURCE_PASSWORD=your_db_password \
  --name rbac-test springboot-rbac-auth
```

## Security Features

* JWT Access Token + Refresh Token architecture
* Access/refresh tokens are typed and validated separately (a refresh token cannot be used to access protected APIs, and vice versa)
* Refresh tokens are stored server-side to support future revocation on role change or account ban
* Role-Based Authorization with multi-role support
* Password Encryption using BCrypt
* Stateless Session Management
* JWT signing secret and database credentials are managed via environment variables only — never committed to source control

## Future Improvements

* Rate limiting and CAPTCHA on login/registration to mitigate brute-force and email enumeration
* Custom exception classes with a global `@ControllerAdvice` for consistent, non-leaky error responses
* Explicit `@PreAuthorize` method-level security review on all admin endpoints (defense in depth alongside URL-pattern rules)
* Full refresh-token revocation flow for account bans and role downgrades
* Email Verification
* Forgot Password Feature
* Milestone-based auto-promotion to Admin (tied to a future scoring/course-completion feature)

## Author

Ashi Kaushik