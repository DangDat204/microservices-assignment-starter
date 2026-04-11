# Auth Service

Authentication and User Management Service for the Task Board application.

## Features

- ✅ User Registration
- ✅ User Login with JWT
- ✅ Password hashing with BCrypt
- ✅ JWT token generation and validation
- ✅ User information retrieval
- ✅ Input validation
- ✅ Global exception handling

## Technology Stack

- **Spring Boot 3.2.5**
- **Spring Security**
- **Spring Data JPA**
- **MySQL 8.0**
- **JWT (JJWT 0.12.5)**
- **Lombok**
- **Java 17**

## Database Schema

```sql
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(100) UNIQUE NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

## API Endpoints

### Register User
```http
POST /api/auth/register
Content-Type: application/json

{
  "username": "john_doe",
  "email": "john@example.com",
  "password": "password123",
  "fullName": "John Doe"
}

Response 201 Created:
{
  "success": true,
  "message": "User registered successfully",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "type": "Bearer",
    "userId": 1,
    "username": "john_doe",
    "email": "john@example.com",
    "fullName": "John Doe"
  }
}
```

### Login
```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "john_doe",
  "password": "password123"
}

Response 200 OK:
{
  "success": true,
  "message": "Login successful",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "type": "Bearer",
    "userId": 1,
    "username": "john_doe",
    "email": "john@example.com",
    "fullName": "John Doe"
  }
}
```

### Validate Token
```http
GET /api/auth/validate
Authorization: Bearer <token>

Response 200 OK:
{
  "success": true,
  "message": "Token is valid",
  "data": true
}
```

### Get User by ID
```http
GET /api/auth/user/{userId}

Response 200 OK:
{
  "success": true,
  "data": {
    "id": 1,
    "username": "john_doe",
    "email": "john@example.com",
    "fullName": "John Doe"
  }
}
```

### Get User by Username
```http
GET /api/auth/user/username/{username}

Response 200 OK:
{
  "success": true,
  "data": {
    "id": 1,
    "username": "john_doe",
    "email": "john@example.com",
    "fullName": "John Doe"
  }
}
```

## Configuration

### Environment Variables

```properties
# Database
SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3316/auth_db
SPRING_DATASOURCE_USERNAME=auth_user
SPRING_DATASOURCE_PASSWORD=auth_pass

# JWT
JWT_SECRET=your-super-secret-jwt-key-change-in-production-at-least-256-bits
JWT_EXPIRATION=86400000
```

### JWT Token Claims

The JWT token contains:
- `sub`: username
- `userId`: user ID
- `email`: user email
- `iat`: issued at timestamp
- `exp`: expiration timestamp

Token validity: **24 hours** (86400000 ms)

## Build & Run

### Local Development

```bash
# Build
mvn clean package

# Run
mvn spring-boot:run

# Or run the jar
java -jar target/auth-service-1.0.0.jar
```

### Docker

```bash
# Build image
docker build -t auth-service:latest .

# Run container
docker run -p 8081:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:mysql://host.docker.internal:3316/auth_db \
  -e SPRING_DATASOURCE_USERNAME=auth_user \
  -e SPRING_DATASOURCE_PASSWORD=auth_pass \
  -e JWT_SECRET=your-secret-key \
  auth-service:latest
```

### Docker Compose

```bash
docker compose up auth-service
```

## Testing

### Manual Testing with cURL

**Register:**
```bash
curl -X POST http://localhost:8081/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "test@example.com",
    "password": "password123",
    "fullName": "Test User"
  }'
```

**Login:**
```bash
curl -X POST http://localhost:8081/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "password123"
  }'
```

**Validate Token:**
```bash
curl -X GET http://localhost:8081/api/auth/validate \
  -H "Authorization: Bearer YOUR_TOKEN_HERE"
```

## Health Check

```bash
curl http://localhost:8081/actuator/health
```

Response:
```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP",
      "details": {
        "database": "MySQL",
        "validationQuery": "isValid()"
      }
    }
  }
}
```

## Error Responses

### User Already Exists (409 Conflict)
```json
{
  "success": false,
  "message": "Username already exists"
}
```

### Invalid Credentials (401 Unauthorized)
```json
{
  "success": false,
  "message": "Invalid username or password"
}
```

### Validation Error (400 Bad Request)
```json
{
  "username": "Username must be between 3 and 100 characters",
  "email": "Email should be valid",
  "password": "Password must be at least 6 characters"
}
```

## Security

- Passwords are hashed using **BCrypt** with default strength (10 rounds)
- JWT tokens are signed with **HMAC-SHA256**
- All endpoints except `/api/auth/**` and `/actuator/**` require authentication
- CSRF protection is disabled (stateless API)
- Sessions are disabled (stateless)

## Dependencies

See `pom.xml` for complete list. Key dependencies:
- `spring-boot-starter-web`
- `spring-boot-starter-security`
- `spring-boot-starter-data-jpa`
- `mysql-connector-j`
- `shared-lib` (internal)
- `jjwt` (JWT)
- `lombok`

## Integration with Other Services

Other services can:
1. Call `/api/auth/validate` to check token validity
2. Call `/api/auth/user/{userId}` to get user details
3. Extract user info from JWT token directly using `JwtUtil` from shared-lib

## Notes

- This service does NOT handle board-level roles (OWNER/MEMBER)
- Board roles are managed by **Board Service**
- This service only handles user authentication and basic user information
