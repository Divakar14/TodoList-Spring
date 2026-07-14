# Todo List API

Spring Boot 3 RESTful Todo List API with JWT authentication, layered architecture, Swagger documentation, and unit/integration tests.

## Stack

- Java 17
- Spring Boot 3.3.x
- Spring Web, Spring Data JPA, Spring Security, Bean Validation
- MySQL for local development
- H2 for integration tests
- JWT via `io.jsonwebtoken` (`jjwt`)
- Springdoc OpenAPI / Swagger UI
- JUnit 5, Mockito, Spring Boot Test, MockMvc
- Maven + JaCoCo

## Setup

### Prerequisites

- Java 17
- MySQL 8+

### Environment variables

- `DB_URL` optional, defaults to `jdbc:mysql://localhost:3306/todo_list_api?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`
- `DB_USERNAME` optional, defaults to `root`
- `DB_PASSWORD` optional, defaults to `password`
- `JWT_SECRET` base64-encoded JWT signing secret
- `JWT_ACCESS_EXPIRATION_MS` optional, defaults to `900000`
- `JWT_REFRESH_EXPIRATION_MS` optional, defaults to `604800000`
- `LOGIN_RATE_LIMIT_MAX_ATTEMPTS` optional, defaults to `5`
- `LOGIN_RATE_LIMIT_WINDOW_SECONDS` optional, defaults to `60`

Example JWT secret generation:

```bash
openssl rand -base64 48
```

## Run

```bash
./mvnw spring-boot:run
```

Swagger UI:

- `http://localhost:8080/swagger-ui.html`

## Tests and coverage

Run all tests:

```bash
./mvnw test
```

Generate coverage report:

```bash
./mvnw verify
```

JaCoCo HTML report:

- `target/site/jacoco/index.html`

## API examples

Register:

```bash
curl -X POST http://localhost:8080/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Alice","email":"alice@example.com","password":"password123"}'
```

Login:

```bash
curl -X POST http://localhost:8080/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"alice@example.com","password":"password123"}'
```

Refresh token:

```bash
curl -X POST http://localhost:8080/refresh-token \
  -H 'Content-Type: application/json' \
  -d '{"refreshToken":"<refresh-token>"}'
```

Create todo:

```bash
curl -X POST http://localhost:8080/todos \
  -H 'Authorization: Bearer <token>' \
  -H 'Content-Type: application/json' \
  -d '{"title":"Buy milk","description":"Pick up milk after work"}'
```

Update todo:

```bash
curl -X PUT http://localhost:8080/todos/1 \
  -H 'Authorization: Bearer <token>' \
  -H 'Content-Type: application/json' \
  -d '{"title":"Buy milk","description":"Pick up oat milk after work","completed":true}'
```

Delete todo:

```bash
curl -X DELETE http://localhost:8080/todos/1 \
  -H 'Authorization: Bearer <token>'
```

List todos:

```bash
curl 'http://localhost:8080/todos?page=1&limit=10&completed=true&sortBy=createdAt&sortDir=desc' \
  -H 'Authorization: Bearer <token>'
```
