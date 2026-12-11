
# MediChannel — Full-stack project foundation

Stack: Next.js App Router + TypeScript + Tailwind CSS, Spring Boot 3 / Java 21 / Maven,
PostgreSQL, Spring Data JPA, Spring Security, WebSocket/STOMP.

## Important status
This is a runnable project foundation with a working public dashboard shell, backend health/API
foundation, PostgreSQL schema and fictional seed data. It is **not a finished/production-ready
implementation of every assignment feature**. Authentication, encryption key management,
booking concurrency, full role-specific workflows, WebSocket authorization, tests and deployment
must be completed and verified before submission. Do not use real patient information.

## Requirements
- Node.js 20.9+ (Node 24 is acceptable)
- Java 21
- Maven 3.9+
- PostgreSQL 16+ (PostgreSQL 18 should work)
- VS Code

## Folder layout
- `frontend/` Next.js web client
- `backend/` Spring Boot REST API
- `database/` schema, seed data and ERD
- `docs/` API and implementation checklist

## 1. Database
Create a database in pgAdmin named `medichannel`.
Open Query Tool and run, in order:
1. `database/schema.sql`
2. `database/seed.sql`

Seed users use deliberately fictional data. The seed passwords are placeholders and are not
valid login credentials; implement the authentication flow and BCrypt seeding before demo.

## 2. Backend
Open a VS Code terminal:
```powershell
cd D:\MediChannel\backend
```
Copy `.env.example` to `.env` and set your local PostgreSQL username/password and strong secrets.
Set environment variables in the terminal (PowerShell example):
```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/medichannel"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="YOUR_LOCAL_POSTGRES_PASSWORD"
$env:JWT_SECRET="replace-with-a-long-random-secret-at-least-32-bytes"
$env:APP_ENCRYPTION_KEY="base64-encoded-32-byte-key"
$env:APP_HMAC_KEY="base64-encoded-secret-key"
mvn spring-boot:run
```
Health check: http://localhost:8080/api/health

Generate a 32-byte AES key (PowerShell):
```powershell
$key = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Fill($key)
[Convert]::ToBase64String($key)
```
Generate a separate HMAC secret similarly. Never commit secrets or `.env`.

## 3. Frontend
Open another VS Code terminal:
```powershell
cd D:\MediChannel\frontend
Copy-Item .env.local.example .env.local
npm install
npm run dev
```
Open http://localhost:3000. `NEXT_PUBLIC_API_BASE_URL` should be `http://localhost:8080/api`.

## 4. VS Code extensions
Install:
- Extension Pack for Java (Microsoft)
- Spring Boot Extension Pack
- PostgreSQL (optional)
- ESLint

## 5. What to implement next
See `docs/IMPLEMENTATION_CHECKLIST.md`. The assignment requires real end-to-end workflows; a page
that only displays static sample values does not satisfy that requirement. Connect each page to
the API and verify the data in pgAdmin.

## Security reminders
- Use BCrypt only for passwords.
- Encrypt personal/medical values with AES-256-GCM using a fresh random IV per value.
- Use keyed HMAC-SHA256 digests for exact-match lookup of encrypted email/NIC.
- JWT should be issued and stored in an HttpOnly cookie by a Next.js Node.js route handler.
- Enforce permissions in Spring Security/service layer, not only in the UI.
- HTTPS/WSS are required in production; local HTTP is for development only.
- Do not log personal data, tokens, medical content or stack traces to users.
