# User Service

Part of the **Real-Time Portfolio Alerts** application. This microservice handles user registration, login and JWT-based authentication.

## Responsibilities

- **US1 – User Registration**: validate input, encrypt the password (BCrypt) and store the user in the database.
- **US2 – Login & Authentication**: verify credentials and issue a JWT for use by other services and the React frontend.

## Tech Stack

| Area | Technology |
|---|---|
| Language | Java 17+ |
| Framework | Spring Boot 3.3.x, Spring Security, Spring Data JPA |
| Database | MySQL |
| Password hashing | BCrypt |
| Auth | JWT (jjwt) |
| Validation | Java 8 `Predicate` |
| Logging | SLF4J + Logback |
| Testing | JUnit 5, Mockito, MockMvc, JaCoCo |
| API testing | Postman |

## Project Structure

```
user-service/
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/com/portfolio/user/
    │   │   ├── UserServiceApplication.java
    │   │   ├── config/        # Security, CORS, JWT properties
    │   │   ├── controller/    # AuthController
    │   │   ├── service/       # UserService + impl
    │   │   ├── repository/    # UserRepository (JPA)
    │   │   ├── entity/        # User
    │   │   ├── dto/           # Request / response objects
    │   │   ├── validation/    # Predicate-based validators
    │   │   ├── security/      # JwtUtil, JwtAuthenticationFilter, CustomUserDetailsService
    │   │   ├── exception/     # Custom exceptions + GlobalExceptionHandler
    │   │   └── util/          # Constants
    │   └── resources/
    │       ├── application.yml
    │       └── logback-spring.xml
    └── test/java/com/portfolio/user/
```

## Prerequisites

- JDK 17 or later
- Maven 3.8+
- MySQL 14+ running locally
- Postman (for API testing)

## Database Setup

Open `MySQL` as the mysql superuser and run:

```sql
CREATE DATABASE portfolio_user_db;
CREATE USER portfolio_admin WITH ENCRYPTED PASSWORD 'your_password';
GRANT ALL PRIVILEGES ON DATABASE portfolio_user_db TO portfolio_admin;

-- MySQL 15+ also needs this:
\c portfolio_user_db
GRANT ALL ON SCHEMA public TO portfolio_admin;
```

## Configuration

`src/main/resources/application.yml`:

```yaml
server:
  port: 8081

spring:
  application:
    name: user-service
  datasource:
    url: jdbc:mysql://localhost:5432/portfolio_user_db
    username: ${DB_USERNAME:portfolio_admin}
    password: ${DB_PASSWORD:your_password}
    driver-class-name: org.mysql.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false

jwt:
  secret: ${JWT_SECRET:change-this-to-a-long-random-secret-of-at-least-32-chars}
  expiration-ms: 3600000   # 1 hour
```

Recommended: set credentials as environment variables instead of hardcoding them.

```bash
# Windows (PowerShell)
$env:DB_USERNAME="portfolio_admin"
$env:DB_PASSWORD="your_password"
$env:JWT_SECRET="your-long-random-secret"

# Linux / macOS
export DB_USERNAME=portfolio_admin
export DB_PASSWORD=your_password
export JWT_SECRET=your-long-random-secret
```

## Build & Run

```bash
mvn clean install
mvn spring-boot:run
```

The service starts on `http://localhost:8081`.

## REST API

Base path: `/api/auth`

### 1. Register

`POST /api/auth/register`

```json
{
  "name": "Ranjith",
  "username": "ranjith",
  "email": "ranjith@example.com",
  "password": "Secret@123"
}
```

| Status | Meaning |
|---|---|
| 201 | User registered successfully |
| 400 | Invalid email format or password rule violation |
| 409 | Username or email already exists |

### 2. Login

`POST /api/auth/login`

```json
{
  "username": "ranjith",
  "password": "Secret@123"
}
```

Success response (200):

```json
{
  "token": "<jwt-token>",
  "tokenType": "Bearer",
  "expiresIn": 3600,
  "username": "ranjith"
}
```

| Status | Meaning |
|---|---|
| 200 | Login successful, JWT returned |
| 401 | Invalid credentials |

Use the token on protected endpoints: `Authorization: Bearer <jwt-token>`

### Error response format

```json
{
  "timestamp": "2026-12-01T10:15:30",
  "status": 400,
  "error": "Bad Request",
  "message": "Password must contain at least one special character",
  "path": "/api/auth/register"
}
```

## Validation Rules

**Email**: must be a valid email syntax.

**Password**:
- Minimum 8 characters
- At least one lowercase and one uppercase letter
- At least one digit
- At least one special character from: `@ # $ % ^ * - _`

Implemented as composable `Predicate<String>` objects in `ValidationPredicates`.

## Security Notes

- Passwords are hashed with BCrypt and never stored or logged in plain text.
- JWT claims: `sub` (username), `userId`, `iat`, `exp`.
- Never commit real DB passwords or the JWT secret to Git.

## Logging

All user actions (register and login, success and failure) are logged using SLF4J/Logback. Logs go to console and `logs/user-service.log`. Passwords are never logged.

## Testing & Code Coverage

```bash
mvn test
mvn jacoco:report
```

Coverage report: `target/site/jacoco/index.html`

| Test | Purpose |
|---|---|
| `ValidationPredicatesTest` | Email and password rules |
| `UserServiceImplTest` | Register / login logic (Mockito) |
| `AuthControllerTest` | REST layer (MockMvc) |
| `JwtUtilTest` | Token generate / validate |
| `UserRepositoryTest` | JPA queries (`@DataJpaTest`) |

## Postman Testing

1. Import the collection from `/postman/user-service.postman_collection.json`.
2. Run **Register** and expect 201.
3. Run **Register** again with the same username and expect 409.
4. Run **Login** and expect 200 with a token.
5. Run **Login** with a wrong password and expect 401.



## Related Services

| Service | Purpose |
|---|---|
| Portfolio Service | Upload and manage holdings, stock master |
| Market Data Service | Live NSE prices |
| Calculation Service | Profit / loss |
| Alert Service | Threshold monitoring |
| Notification Service | Email alerts |

## Author

Ranjith
