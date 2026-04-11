# API Gateway

## Overview

The API Gateway serves as the single entry point for all client requests. It routes incoming requests to the appropriate backend microservice.

## Responsibilities

- **Request routing**: Forward requests to the correct service
- **Load balancing**: Distribute traffic (if applicable)
- **Authentication**: Validate tokens/credentials (optional)
- **Rate limiting**: Protect services from overload (optional)
- **CORS handling**: Allow frontend cross-origin requests
- **Request/Response transformation**: Modify headers, paths as needed

## Tech Stack

| Component  | Choice             |
|------------|--------------------|
| Approach   | Express + http-proxy-middleware |

## Routing Table

| External Path        | Target Service | Internal URL                   |
|----------------------|----------------|--------------------------------|
| `/api/auth/*`        | Auth Service   | `http://auth-service:8080/*`   |
| `/api/boards/*`      | Board Service  | `http://board-service:8080/*`  |
| `/api/tasks/*`       | Task Service   | `http://task-service:8080/*`   |
| `/api/query/*`       | Query Service  | `http://query-service:8080/*`  |
| `/api/ai/*`          | AI Service     | `http://ai-service:8080/*`     |

## Authentication Behavior

- Public passthrough: `/api/auth/*`
- JWT-protected at gateway: `/api/boards/*`, `/api/tasks/*`, `/api/query/*`
- Token validation is delegated to Auth Service endpoint `/api/auth/validate`

## Running

```bash
# From project root
docker compose up gateway --build

# Local only
npm --prefix gateway install
node gateway/src/server.js
```

## Configuration

The gateway uses Docker Compose networking. Services are accessible by their
service names defined in `docker-compose.yml` (e.g., `service-a`, `service-b`).

Environment variables used by gateway:

- `PORT` (default `8080`)
- `AUTH_SERVICE_URL`
- `BOARD_SERVICE_URL`
- `TASK_SERVICE_URL`
- `QUERY_SERVICE_URL`
- `AI_SERVICE_URL`

## Notes

- Use service names (not `localhost`) for upstream URLs inside Docker
- The gateway exposes port 8080 to the host
