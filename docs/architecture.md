# Kiến trúc Hệ thống — Nền tảng Cộng tác trên bảng Kanban

> Tài liệu này được hoàn thành **sau** [Phân tích và Thiết kế](analysis-and-design.md).
> Dựa trên các Ứng viên Dịch vụ và Yêu cầu Không-chức năng đã xác định, lựa chọn các mô hình kiến trúc phù hợp và thiết kế kiến trúc triển khai cho Hệ thống Quản lý Bảng Kanban.

**Tài liệu tham khảo:**
1. *Service-Oriented Architecture: Analysis and Design for Services and Microservices* — Thomas Erl (2nd Edition)
2. *Microservices Patterns: With Examples in Java* — Chris Richardson
3. *Building Event-Driven Microservices* — Adam Bellemare
4. *Bài tập — Phát triển phần mềm hướng dịch vụ* — Hung Dang

---

## 1. Pattern Selection

Select patterns based on business/technical justifications from your analysis.

| Pattern | Selected? | Business/Technical Justification |
|---------|-----------|----------------------------------|
| **API Gateway** | ✅ Có | Cung cấp điểm vào (entry point) duy nhất, tập trung xác thực, phối hợp định tuyến đến các microservice, giảm độ phức tạp phía client, quản lý các mối quan tâm xuyên suốt hệ thống |
| **Database per Service** | ✅ Có | Auth Service, Board Service, Task Service, Query Service mỗi cái sở hữu database độc lập (auth_db, task_db, query_db). Đảm bảo tính độc lập của service và khả năng mở rộng/triển khai độc lập |
| **Shared Database** | ❌ Không | Không áp dụng — mỗi service sở hữu dữ liệu của mình để duy trì tính độc lập và tránh tight coupling |
| **Event-driven / Message Queue** | ✅ Có | RabbitMQ cho phép giao tiếp không đồng bộ giữa Task Service (write model) và Query Service (read model). Tách biệt các service, cho phép mở rộng quy mô, đảm bảo event publishing không bị chặn |
| **CQRS** | ✅ Có | Tách rõ ràng: Task Service xử lý ghi (create, update, delete), Query Service xử lý các truy vấn được tối ưu hóa từ denormalized read model. Cải thiện hiệu suất đọc (mục tiêu 100+ ops/sec) |
| **Service Registry / Discovery** | ✅ Có | Docker Compose DNS cho phép khám phá service-to-service. Các service tham chiếu nhau qua hostname (ví dụ: `http://auth-service:8080`) thay vì IP cứng |
| **Health Checks** | ✅ Có | Mỗi service expose endpoint `GET /health` để giám sát và orchestration (Docker Compose health probes) |

> Reference: *Microservices Patterns* — Chris Richardson, chapters on decomposition, data management, and communication patterns.

---

## 2. System Components & Tech Stack

Complete system breakdown with responsibilities, technologies, and deployment ports.

| Component | Responsibility | Tech Stack | Port |
|-----------|----------------|-----------|------|
| **Frontend** | Giao diện người dùng React — tạo bảng, quản lý task, cập nhật thời gian thực | React.js (ES6+), Axios, CSS3 | 3000 |
| **API Gateway** | Điểm vào duy nhất — định tuyến request, xác thực JWT, rate limiting, logging | Node.js, Express, http-proxy-middleware | 8080 |
| **Auth Service** | Xác thực người dùng, cấp phát/xác thực token JWT, xác minh thông tin đăng nhập | Java, Spring Boot, Spring Data JPA, MySQL 8.0 | 8081 |
| **Board Service** | CRUD bảng, quản lý thành viên (role OWNER/MEMBER), kiểm tra quyền | Java, Spring Boot, Spring Data JPA, MySQL 8.0 | 8082 |
| **Task Service** | CRUD task, quy trình trạng thái, bình luận, phát hành sự kiện (write model) | Java, Spring Boot, Spring Data JPA, MySQL 8.0, RabbitMQ | 8083 |
| **Query Service** | Truy vấn read-model tối ưu hóa với lọc, tìm kiếm, phân trang (read side CQRS) | Java, Spring Boot, Spring Data JPA, MySQL 8.0, RabbitMQ Consumer | 8084 |
| **Notification Service** | Message broker consumer cho sự kiện domain (TASK_ASSIGNED, DEADLINE_WARNING) | Java, Spring Boot, RabbitMQ Consumer | 8085 |
| **RabbitMQ** | Message broker không đồng bộ cho các sự kiện domain (TASK_CREATED, TASK_UPDATED, TASK_DELETED) | RabbitMQ 3.9+, AMQP 0.9.1 | 5672 (AMQP), 15672 (Management UI) |
| **MySQL Auth DB** | Dữ liệu xác thực người dùng (users, credentials, JWT tokens) — auth_db | MySQL 8.0 | 3306 |
| **MySQL Task DB** | Dữ liệu bảng, task, bình luận, và thành viên — task_db | MySQL 8.0 | 3307 |
| **MySQL Query DB** | Denormalized read model để truy vấn tối ưu — query_db | MySQL 8.0 | 3308 |

### Network Configuration
- Tất cả các service chạy trong Docker Compose network (`app-network`)
- Giao tiếp giữa các service qua Docker DNS (`<service-name>:<port>`)
- Ví dụ: Task Service gọi Board Service qua `http://board-service:8080`
- Frontend giao tiếp với Gateway qua máy chủ (`http://localhost:8080`)

---

## 3. Inter-Service Communication

### 3.1 Communication Types

- **Đồng bộ (HTTP/REST)**: Request-response qua Gateway, inter-service calls cho các phụ thuộc dữ liệu
- **Không đồng bộ (RabbitMQ)**: Event publishing cho CQRS, mô hình eventual consistency
- **Khám phá dựa trên DNS**: Các service được tham chiếu bằng container hostname trong Docker network

### 3.2 Inter-Service Communication Matrix

| From → To | Frontend | Gateway | Auth Service | Board Service | Task Service | Query Service | Notification Service | RabbitMQ |
|-----------|----------|---------|--------------|---------------|--------------|---------------|-----------------------|----------|
| **Frontend** | — | HTTP/REST | — | — | — | — | — | — |
| **Gateway** | — | — | HTTP/REST (POST /api/auth/validate) | HTTP/REST (forward) | HTTP/REST (forward) | HTTP/REST (forward) | — | — |
| **Auth Service** | — | — | — | HTTP/REST (verify user) | HTTP/REST (verify user) | — | — | — |
| **Board Service** | — | — | HTTP/REST (verify user) | — | HTTP/REST (check membership) | — | — | — |
| **Task Service** | — | — | HTTP/REST (verify user, enrich TASK_ASSIGNED) | HTTP/REST (check board membership) | — | — | — | **Async (publish events)** |
| **Query Service** | — | — | — | HTTP/REST (join enrichment) | — | — | — | **Async (subscribe events)** |
| **Notification Service** | — | — | — | — | — | — | — | **Async (subscribe events)** |
| **RabbitMQ** | — | — | — | — | **Publish events** | **Consume events** | **Consume events** | — |

**Chú giải Mô hình Giao tiếp:**
- ✅ **Đồng bộ**: Gọi HTTP/REST trực tiếp với request-response
- ✅ **Không đồng bộ**: Fire-and-forget qua broker sự kiện (RabbitMQ)
- ❌ **Không Trực tiếp**: Duy trì tính tách biệt của service

### 3.3 Event Flow (Pub/Sub via RabbitMQ)

```
Task Service (Phát hành)
    ├─ TASK_CREATED (boardId, title, status, priority, deadline...)
    ├─ TASK_UPDATED (boardId, title, status, priority, deadline...)
    ├─ TASK_DELETED (boardId, deletedAt)
    ├─ TASK_ASSIGNED (assigneeId, assigneeName, assigneeEmail, boardId)
    └─ COMMENT_ADDED (taskId, authorId, content, createdAt)
        │
        ├─→ Query Service (Đăng ký)
        │    └─ Cập nhật denormalized read model
        │       với priority, deadline, priority fields
        │
        └─→ Notification Service (Đăng ký)
             └─ Gửi thông báo email cho TASK_ASSIGNED & DEADLINE_WARNING
```

### 3.4 Synchronous Call Chains

**Luồng Tạo Task:**
```
Frontend
  ↓ (1) HTTP POST /api/tasks + JWT token (boardId, title, description, priority, deadline, assigneeId)
Gateway
  ↓ (2) Xác thực token với Auth Service (/api/auth/validate)
Auth Service → Trả về userId
  ↓ (3) Forward đến Task Service với userId
Task Service
  ↓ (4) Kiểm tra thành viên bảng với Board Service (/api/boards/{boardId})
Board Service → Xác nhận user là thành viên
  ↓ (5) Chèn task, phát hành sự kiện TASK_CREATED với priority & deadline
RabbitMQ
  ├─→ Query Service (Đăng ký) → Cập nhật read model
  └─→ Query Service nhận sự kiện → Trả về kết quả 201 Created
Frontend ← Hiển thị task mới với priority & deadline
```

**Luồng Cập nhật Task & Gán Nhiệm vụ (Batch):**
```
Frontend
  ↓ (1) HTTP PATCH /api/tasks/assignments (boardId, assigneeId, taskIds[])
Gateway
  ↓ (2) Xác thực token
Auth Service → Trả về userId
  ↓ (3) Forward đến Task Service
Task Service
  ↓ (4) Xác nhận OWNER của bảng
Board Service → Xác nhận quyền
  ↓ (5) Cập nhật assigneeId cho tất cả taskIds
  ↓ (6) Gọi Auth Service để lấy assigneeEmail & assigneeName
  ↓ (7) Phát hành TASK_ASSIGNED event với thông tin người được gán
RabbitMQ
  ├─→ Query Service (Đăng ký) → Cập nhật read model
  └─→ Notification Service (Đăng ký) → Gửi email thông báo
Frontend ← Phản hồi 200 OK
```

---

## 4. Architecture Diagrams

### 4.1 High-Level System Architecture


![Architecture DiagramsService](./asset/architeture.png)

### 4.2 Logical Service Layers

```
┌─────────────────────────────────────────────────────┐
│                  Presentation Layer                  │
│            Frontend (React) - Port 3000              │
└──────────────────────┬──────────────────────────────┘
                       │ HTTP/REST
┌──────────────────────▼──────────────────────────────┐
│                   API Gateway                        │
│          Port 8080 - Request Routing                │
│      Authentication & Authorization & Logging       │
│              CORS & Rate Limiting                    │
└─────┬────────────┬───────────────┬───────┬──────────┘
      │            │               │       │
┌─────▼─┐  ┌──────▼──┐  ┌────────▼────┐  ┌▼──────────┬───────────┐
│ Auth  │  │ Board   │  │ Task        │  │ Query     │Notif.    │
│Service│  │Service  │  │Service      │  │Service    │Service   │
│(8081) │  │(8082)   │  │(8083)       │  │(8084)     │(8085)    │
└────┬──┘  └────┬────┘  │             │  │           │          │
     │         │      ┌─┴─────┐       │  │           │          │
     │         │      │       │       │  │           │          │
     ▼         ▼      ▼       ▼       ▼  ▼           ▼          ▼
   ┌──────────────────────────────────────────────────────────────┐
   │           Database & Event Layer                              │
   │ MySQL Auth DB | Task DB | Query DB |        RabbitMQ        │
   │   (3306)      | (3307)  | (3308)  | (5672 AMQP, 15672 UI)  │
   └──────────────────────────────────────────────────────────────┘
```

### 4.3 Data and Event Flow (CQRS Pattern)

```
Write Model (Command Side)         Read Model (Query Side)
─────────────────────────          ────────────────────────

Task Service                        Query Service
 ├─ POST /api/tasks                 ├─ GET /api/query/tasks
 ├─ PUT /api/tasks/{id}             ├─ GET /api/query/tasks/{id}
 ├─ PATCH /api/tasks/{id}/status    │
 └─ DELETE /api/tasks/{id}          │
        │                           │
        ├─ Ghi vào task_db          │
        │                           │
        └─> Phát hành Sự kiện ──────┼─> Đăng ký Sự kiện
            (TASK_CREATED)          │
            (TASK_UPDATED)          ├─ Cập nhật query_db
            (TASK_DELETED)          │   (denormalized)
            (COMMENT_ADDED)         │
                                    └─ Phản hồi (Đọc nhanh)
```

---

## 5. Deployment Architecture

### 5.1 Containerization

- **Tất cả các service được containerized** sử dụng Docker
- Từng `Dockerfile` cho mỗi service
- Multi-stage builds để tối ưu hóa kích thước image
- Các biến môi trường được inject qua `.env`

### 5.2 Orchestration

- **Docker Compose** cho local development và testing
- Một lệnh duy nhất để khởi động toàn bộ hệ thống: `docker compose up --build`
- Service healthchecks được định nghĩa trong `docker-compose.yml`
- Auto-restart policies cho resilience
- Tối ưu hóa startup time qua `depends_on` conditions

### 5.3 Deploy Commands

```bash
# Local development với full rebuild
docker compose up --build

# Xem logs
docker compose logs -f <service-name>

# Dừng services
docker compose down

# Triển khai production
docker compose -f docker-compose.yml up -d
```

### 5.4 Environment Configuration

Các biến môi trường định nghĩa trong tệp `.env`:
```env
# Frontend
REACT_APP_GATEWAY_URL=http://localhost:8080

# Gateway
PORT=8080
AUTH_SERVICE_URL=http://auth-service:8080
BOARD_SERVICE_URL=http://board-service:8080
TASK_SERVICE_URL=http://task-service:8080
QUERY_SERVICE_URL=http://query-service:8080
JWT_SECRET=your-super-secret-jwt-key

# Auth Service
SERVER_PORT=8080
SPRING_DATASOURCE_URL=jdbc:mysql://auth-db:3306/auth_db
SPRING_DATASOURCE_USERNAME=auth_user
SPRING_DATASOURCE_PASSWORD=auth_pass
JWT_EXPIRATION=86400000

# Task Service
SPRING_DATASOURCE_URL=jdbc:mysql://task-db:3306/task_db
SPRING_RABBITMQ_HOST=rabbitmq
SPRING_RABBITMQ_PORT=5672

# Query Service
SPRING_DATASOURCE_URL=jdbc:mysql://query-db:3306/query_db
SPRING_RABBITMQ_HOST=rabbitmq
```

### 5.5 Health Checks & Monitoring

Tất cả các service expose health check endpoint:
```bash
curl http://localhost:8080/health
curl http://localhost:8081/health
curl http://localhost:8082/health
curl http://localhost:8083/health
curl http://localhost:8084/health
```

Health check probe từ Docker Compose:
```yaml
healthcheck:
  test: ["CMD", "curl", "-f", "http://localhost:8080/actuator/health"]
  interval: 30s
  timeout: 10s
  retries: 3
  start_period: 40s
```



### 5.6 Network Isolation

```
Docker Network: app-network
├── Frontend (3000)
├── Gateway (8080)
├── Auth Service (8081) — Xác thực, register, lấy user profile
├── Board Service (8082) — Quản lý bảng và thành viên
├── Task Service (8083) — CRUD task, gán nhiệm vụ (batch), phát hành sự kiện
├── Query Service (8084) — Truy vấn read-model with priority/deadline filters
├── Notification Service (8085) — Consumer cho TASK_ASSIGNED & DEADLINE_WARNING events
├── RabbitMQ (5672 AMQP, 15672 UI)
├── MySQL Auth DB (3306)
├── MySQL Task DB (3307)
└── MySQL Query DB (3308)

Service discovery qua DNS:
- auth-service:8080
- board-service:8080
- task-service:8080
- query-service:8080
- notification-service:8080
- rabbitmq:5672

