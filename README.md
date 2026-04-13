# Kanban Board Task Management System — Microservices Assignment

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

> Một hệ thống quản lý nhiệm vụ hướng dịch vụ (Microservices) với kiến trúc CQRS, event-driven, và hỗ trợ cộng tác nhóm thời gian thực.

> **Mới với repo này?** Xem [`GETTING_STARTED.md`](GETTING_STARTED.md) để tìm hướng dẫn setup và workflow.

---

## Thành viên nhóm

| Họ tên | MSSV | Vai trò | Đóng góp |
|--------|------|--------|----------|
|        |      |        |          |

---

## Business Process

**Lĩnh vực:** Năng suất hợp tác & Quản lý dự án

**Mô tả:** Hệ thống tự động hóa việc quản lý nhiệm vụ cho các nhóm phân tán, hỗ trợ:
- Tạo & chia sẻ bảng Kanban
- Tạo, gán, cập nhật trạng thái nhiệm vụ (TODO → IN_PROGRESS → DONE)
- Thêm bình luận & cộng tác trên nhiệm vụ
- Xác thực người dùng với JWT
- Phân quyền dựa trên vai trò (OWNER/MEMBER)
- Thông báo email cho các sự kiện nhiệm vụ
- Truy vấn & lọc nhiệm vụ với ưu tiên (priority) và deadline

**Kiến trúc:** Event-Driven Microservices với CQRS pattern
- Write model (Task Service) cho ghi dữ liệu
- Read model (Query Service) tối ưu cho truy vấn
- Event bus (RabbitMQ) cho giao tiếp bất đồng bộ
- Multiple databases cho cô lập dữ liệu

---

## Architecture

![Architecture](./docs/asset/Architecture.png)

| Component | Chức năng | Tech Stack | Port |
|-----------|----------|-----------|------|
| **Frontend** | Giao diện React | React.js, Axios, CSS3 | 3000 |
| **API Gateway** | Định tuyến, xác thực, CORS | Node.js, Express | 8080 |
| **Auth Service** | Đăng ký, đăng nhập, JWT validation | Java, Spring Boot, MySQL | 8081 |
| **Board Service** | CRUD bảng, quản lý thành viên | Java, Spring Boot, MySQL | 8082 |
| **Task Service** | CRUD task, gán nhiệm vụ, events | Java, Spring Boot, MySQL, RabbitMQ | 8083 |
| **Query Service** | Truy vấn read-model (CQRS) | Java, Spring Boot, MySQL, RabbitMQ | 8084 |
| **Notification Service** | Consumer email notifications | Java, Spring Boot, RabbitMQ | 8085 |
| **RabbitMQ** | Message broker | RabbitMQ | 5672 |

> Full documentation: [`docs/architecture.md`](docs/architecture.md) · [`docs/analysis-and-design.md`](docs/analysis-and-design.md)

---

## Getting Started

### Prerequisites

- Docker & Docker Compose
- Java 11+ (for local development)
- Node.js 14+ (for Gateway local development)

### Setup & Run

```bash
# Clone repository
git clone <your-repo-url>
cd microservices-assignment-starter

# Copy environment file
cp .env.example .env

# Build và khởi chạy tất cả services
docker compose up --build
```

Tất cả services sẽ khởi động cùng lúc. Đợi khoảng 30-40 giây để DB & services ready.

### Verify Services

```bash
# Check all services health
curl http://localhost:8080/health       # Gateway
curl http://localhost:8081/health       # Auth Service
curl http://localhost:8082/health       # Board Service
curl http://localhost:8083/health       # Task Service
curl http://localhost:8084/health       # Query Service
curl http://localhost:8085/health       # Notification Service

# RabbitMQ Management UI
open http://localhost:15672             # Username: guest, Password: guest
```

### Sample API Calls

```bash
# 1. Register user
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john.doe",
    "password": "securePass123",
    "email": "john@example.com",
    "fullName": "John Doe"
  }'

# 2. Login
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "john.doe", "password": "securePass123"}'
# Response sẽ chứa token

# 3. Tạo bảng (sử dụng token từ login)
TOKEN="<token-từ-login>"
curl -X POST http://localhost:8080/api/boards \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "Q2 Planning"}'

# 4. Tạo task
curl -X POST http://localhost:8080/api/tasks \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "boardId": 1,
    "title": "Implement Dashboard",
    "priority": "HIGH",
    "deadline": "2026-04-20T23:59:59Z"
  }'

# 5. Query tasks với filters
curl "http://localhost:8080/api/query/tasks?boardId=1&status=TODO&priority=HIGH" \
  -H "Authorization: Bearer $TOKEN"
```

---

## API Documentation

**Command Services (Write Model):**
- [Auth Service — OpenAPI Spec](docs/api-specs/auth-service.yaml) — Register, Login, Validate Token, User Profile
- [Board Service — OpenAPI Spec](docs/api-specs/board-service.yaml) — Board CRUD, Member Management
- [Task Service — OpenAPI Spec](docs/api-specs/task-service.yaml) — Task CRUD, Assignments, Comments, Events

**Query Services (Read Model):**
- [Query Service — OpenAPI Spec](docs/api-specs/query-service.yaml) — Task Queries with Filters (Priority, Deadline, Status)

**Event Consumers:**
- [Notification Service — OpenAPI Spec](docs/api-specs/notification-service.yaml) — Email Notifications (Event Consumer)

## Key Design Patterns

✅ **CQRS (Command Query Responsibility Segregation)**
- Task Service handles writes (commands)
- Query Service handles reads (queries)
- Decoupled via event bus

✅ **Event-Driven Architecture**
- RabbitMQ pub/sub for async communication
- Events: TASK_CREATED, TASK_UPDATED, TASK_DELETED, TASK_ASSIGNED, COMMENT_ADDED
- Eventual consistency model

✅ **Database per Service**
- Auth DB for user authentication
- Task DB for boards & tasks
- Query DB for denormalized read model
- Independent scaling & deployment

✅ **JWT-based Authentication**
- Stateless auth tokens
- 24-hour expiration
- Role-based access control (OWNER/MEMBER)

---

## Development

### Build individual service

```bash
# Auth Service
cd services/auth-service
mvn clean package
java -jar target/auth-service-1.0.0.jar

# Gateway (local)
cd gateway
npm install
node src/server.js
```

### View logs

```bash
# All services
docker compose logs -f

# Specific service
docker compose logs -f task-service
docker compose logs -f notification-service
```

### Stop & cleanup

```bash
# Stop all containers
docker compose down

# Remove volumes (local data)
docker compose down -v
```

---

## Documentation

- 📋 [Analysis & Design](docs/analysis-and-design.md) — Business process, service decomposition, contracts
- 🏗️ [Architecture](docs/architecture.md) — System design, communication patterns, deployment
- 📍 [Getting Started](GETTING_STARTED.md) — Setup guide & workflow

---

## License

MIT License - See [LICENSE](LICENSE) for details.

> Template by [Hung Dang](https://github.com/hungdn1701)
