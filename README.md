# Secure Digital Banking Application on Azure

A GitHub-ready, two-tier digital banking application built with Java 21, Spring Boot,
HTML, CSS, JavaScript, and Azure SQL Database. The application is designed for deployment
to a private Linux Azure App Service through an Azure DevOps self-hosted agent.

> This is a production-style training project. It is not a certified core-banking platform
> and must undergo organization-specific security, regulatory, threat-model, penetration,
> resilience, and compliance reviews before handling real customer funds.

## Features

- Customer registration and login
- BCrypt password hashing
- Stateless JWT authentication
- Account summary and masked account numbers
- Recent transaction history
- Atomic account-to-account transfer
- Pessimistic locking and deterministic lock order
- Idempotency key protection against duplicate transfers
- Audit-event persistence
- Health and readiness endpoints
- Azure SQL production profile
- Azure Key Vault references through App Service settings
- Azure DevOps multi-stage build, test, package, deploy, and health verification
- Responsive static frontend packaged inside the Spring Boot JAR

## Application architecture

```mermaid
flowchart LR
    User[Approved user / Web VM] -->|HTTPS 443| PE[App Service Private Endpoint]
    PE --> App[Linux App Service - Java 21]
    App -->|VNet Integration| SQLPE[Azure SQL Private Endpoint]
    App -->|Managed Identity| KV[Azure Key Vault]
    Agent[Ubuntu self-hosted Azure DevOps agent] -->|Private deployment| App
    DBVM[Windows DB VM + SSMS] -->|TCP 1433| SQLPE
```

## Runtime flow

1. The browser loads the frontend from the Spring Boot JAR.
2. Login sends credentials to `POST /api/auth/login`.
3. Spring Security verifies the BCrypt password.
4. The API returns a signed JWT.
5. The browser stores the token in session storage and includes it in API calls.
6. A transfer request includes a unique `Idempotency-Key`.
7. The service locks both accounts, validates ownership and balance, updates both balances,
   inserts debit and credit records, and commits everything in one SQL transaction.

## Repository structure

```text
secure-digital-banking-app/
├── azure-pipelines.yml
├── database/
│   ├── 001-create-schema.sql
│   └── 002-create-demo-user.sql
├── docs/
│   └── app-service-settings.md
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/contoso/banking/
    │   └── resources/
    │       ├── application.yml
    │       ├── application-local.yml
    │       ├── application-azure.yml
    │       └── static/
    └── test/
```

## Local prerequisites

- Java 21
- Maven 3.9+
- Git

## Run locally

```bash
mvn spring-boot:run
```

Open:

```text
http://localhost:8080/login.html
```

Demo credentials:

```text
Email: demo@contosobank.com
Password: Demo@12345
```

The local profile uses an in-memory H2 database and seeds two demo accounts.

## Build and test

```bash
mvn clean verify
```

The executable artifact is:

```text
target/banking-app.jar
```

Run it:

```bash
java -jar target/banking-app.jar
```

## Azure SQL preparation

Connect from the approved Windows Database VM using SSMS and run:

```text
database/001-create-schema.sql
```

The Azure profile uses `ddl-auto=validate`; therefore, the application validates schema
compatibility but does not create or modify production tables.

## Required App Service settings

```text
SPRING_PROFILES_ACTIVE=azure
DB_URL=@Microsoft.KeyVault(SecretUri=https://<vault>.vault.azure.net/secrets/db-url/)
DB_USERNAME=@Microsoft.KeyVault(SecretUri=https://<vault>.vault.azure.net/secrets/db-username/)
DB_PASSWORD=@Microsoft.KeyVault(SecretUri=https://<vault>.vault.azure.net/secrets/db-password/)
JWT_SECRET=@Microsoft.KeyVault(SecretUri=https://<vault>.vault.azure.net/secrets/jwt-secret/)
```

The App Service system-assigned managed identity needs only the minimum Key Vault secret
read permission. No Key Vault credential is committed to this repository.

## Azure DevOps variable group

Create variable group `banking-dev`:

| Variable | Example |
|---|---|
| `azureServiceConnection` | `sc-banking-azure` |
| `resourceGroupName` | `rg-secure-banking-dev` |
| `webAppName` | `app-secure-banking-dev` |
| `databaseUrlSecretUri` | Key Vault secret URI |
| `databaseUsernameSecretUri` | Key Vault secret URI |
| `databasePasswordSecretUri` | Key Vault secret URI |
| `jwtSecretUri` | Key Vault secret URI |

Do not store secret values directly in YAML.

## Pipeline flow

```text
Commit
  -> Maven clean verify
  -> Publish tests
  -> Package banking-app.jar
  -> Publish pipeline artifact
  -> Download the same artifact
  -> Deploy through private self-hosted agent
  -> Configure Key Vault references
  -> Verify /actuator/health
```

## Main API endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/auth/register` | Register customer |
| POST | `/api/auth/login` | Authenticate |
| GET | `/api/profile` | Current customer |
| GET | `/api/accounts` | Customer accounts |
| GET | `/api/accounts/{id}` | Account and transactions |
| POST | `/api/transfers` | Atomic internal transfer |
| GET | `/actuator/health` | Health check |

`POST /api/transfers` requires:

```text
Authorization: Bearer <token>
Idempotency-Key: <unique-client-generated-value>
```

## Security design

- Passwords are never stored in plaintext.
- Public SQL connectivity is not required by the application.
- Database credentials are resolved from Key Vault references.
- Account ownership is checked server-side.
- Account numbers returned to the UI are masked.
- Transfer updates occur inside one database transaction.
- Duplicate submissions are blocked with unique references.
- Browser security headers include a restrictive Content Security Policy.
- Error responses do not expose stack traces or database details.
- Azure production schema is validated rather than auto-created.

## Recommended production improvements

- Replace custom customer JWT login with Microsoft Entra External ID or an approved identity provider.
- Add MFA, refresh-token rotation, token revocation, and device/session risk controls.
- Use Flyway or Liquibase for controlled database migrations.
- Add fraud screening, transfer limits, sanctions checks, beneficiary approval, and step-up authentication.
- Use Application Insights, structured JSON logging, distributed tracing, and security alerting.
- Add SAST, dependency scanning, secret scanning, DAST, SBOM generation, and signed artifacts.
- Add rate limiting, WAF, private DNS validation, backup/restore testing, DR, and chaos testing.
- Add immutable audit storage and retention controls.
- Add comprehensive integration, concurrency, security, and performance tests.

## License

Training and demonstration use.
