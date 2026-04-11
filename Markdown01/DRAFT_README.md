# DRAFT README - Tiến Trình Dự Án Microservices

> **Lưu ý**: File này để tracking tiến trình và giải thích code cho giáo viên.  
> Chưa phải README chính thức cuối cùng.

---

## 📊 TỔNG QUAN TIẾN TRÌNH

**Tổng số tasks**: 51  
**Đã hoàn thành**: 8 tasks (16%)  
**Đang pending**: 43 tasks (84%)

### ✅ Đã Hoàn Thành

#### **Phase 1: Infrastructure (2/2 tasks - 100%)**
- ✅ Docker Compose với 3 MySQL databases + RabbitMQ
- ✅ Shared Library (JWT, Event models, DTOs)

#### **Phase 2: Auth Service (6/6 tasks - 100%)**
- ✅ Spring Boot project setup
- ✅ User entity + JPA Repository
- ✅ Register endpoint (POST /api/auth/register)
- ✅ Login endpoint (POST /api/auth/login)
- ✅ JWT token generation & validation
- ✅ Dockerfile

### ⏳ Chưa Làm (43 tasks)
- Phase 3-10: Board, Task, Query, AI, Notification, Gateway, Frontend, Testing

---

## 🎯 SO SÁNH VỚI YÊU CẦU BAN ĐẦU

### YÊU CẦU BẮT BUỘC (Để pass + điểm khá)

| Chức năng | Trạng thái | Ghi chú |
|-----------|-----------|---------|
| **Login / JWT** | ✅ XONG | Auth Service hoàn chỉnh |
| **2 Role: OWNER, MEMBER** | ⏳ Chưa | Sẽ làm ở Board Service |
| - OWNER: Tạo/xóa board, thêm/xóa member | ⏳ Chưa | Phase 3 |
| - MEMBER: Xem board, tạo/update task | ⏳ Chưa | Phase 3-4 |
| **CRUD Task** | ⏳ Chưa | Phase 4 |
| **Comment vào task** | ⏳ Chưa | Phase 4 |
| **Board** | ⏳ Chưa | Phase 3 |
| **Status workflow** | ⏳ Chưa | Phase 4 |
| **AI generate task** | ⏳ Chưa | Phase 6 |
| **CQRS (tách command/query)** | 🔧 Đã setup | Infrastructure sẵn sàng |
| **RabbitMQ (event)** | 🔧 Đã setup | RabbitMQ running, chưa dùng |
| **Notification (email khi assign task)** | ⏳ Chưa | Phase 7 |
| **Search task** | ⏳ Chưa | Phase 5 |
| **Priority color** | ⏳ Chưa | Phase 9 Frontend |

### CHỨC NĂNG THÊM

| Chức năng | Trạng thái |
|-----------|-----------|
| **Deadline warning (email)** | ⏳ Chưa |

### CÔNG NGHỆ & SERVICES

| Service | Trạng thái | Port |
|---------|-----------|------|
| **1. Auth Service** | ✅ XONG | 8081 |
| **2. Board Service** | ⏳ Chưa | 8082 |
| **3. Task Service (Command)** | ⏳ Chưa | 8083 |
| **4. Query Service (Read)** | ⏳ Chưa | 8084 |
| **5. AI Service** | ⏳ Chưa | 8085 |
| **6. Notification Service** | ⏳ Chưa | 8086 |
| **7. API Gateway** | ⏳ Chưa | 8080 |
| **8. Frontend (React)** | ⏳ Chưa | 3000 |
| **9. RabbitMQ** | ✅ RUNNING | 5672, 15672 |
| **10. MySQL Databases** | ✅ RUNNING | 3316, 3307, 3308 |

---

## 📁 CẤU TRÚC CODE ĐÃ TẠO

```
microservices-assignment-starter/
├── .env                              ✅ Environment variables
├── docker-compose.yml                ✅ Infrastructure orchestration
│
├── docs/                             ✅ Documentation
│   ├── infrastructure.md             ✅ Infrastructure setup guide
│   ├── phase-1-completed.md          ✅ Phase 1 summary
│   └── phase-2-completed.md          ✅ Phase 2 summary
│
├── scripts/                          ✅ Automation scripts
│   ├── validate-infrastructure.ps1   ✅ Infrastructure validation
│   └── test-auth-service.ps1         ✅ Auth service tests (12 tests)
│
└── services/
    ├── shared-lib/                   ✅ Shared library
    │   ├── pom.xml
    │   └── src/main/java/com/taskboard/shared/
    │       ├── dto/                  ✅ ApiResponse, ErrorResponse, UserDto
    │       ├── enums/                ✅ TaskStatus, Priority, BoardRole, EventType
    │       ├── event/                ✅ TaskEvent
    │       └── util/                 ✅ JwtUtil, RabbitMQConstants
    │
    └── auth-service/                 ✅ Authentication Service
        ├── pom.xml
        ├── Dockerfile
        ├── README.md
        └── src/main/java/com/taskboard/auth/
            ├── AuthServiceApplication.java
            ├── config/               ✅ SecurityConfig
            ├── controller/           ✅ AuthController
            ├── dto/                  ✅ RegisterRequest, LoginRequest, AuthResponse
            ├── entity/               ✅ User
            ├── exception/            ✅ GlobalExceptionHandler
            ├── repository/           ✅ UserRepository
            └── service/              ✅ AuthService
```

---

## 🔧 CHI TIẾT TECHNICAL ĐÃ IMPLEMENT

### 1. Infrastructure Layer ✅

**Docker Compose:**
- 3 MySQL databases (auth, task write, query read)
- RabbitMQ with management UI
- Health checks cho tất cả services
- Persistent volumes
- Bridge network

**Shared Library:**
- JWT utilities (generate, validate, extract claims)
- Event models cho RabbitMQ
- Common DTOs và enums
- RabbitMQ constants (exchanges, queues, routing keys)

### 2. Auth Service ✅

**Technology:**
- Spring Boot 3.2.5
- Spring Security
- Spring Data JPA
- MySQL 8.0
- JWT (JJWT 0.12.5)
- BCrypt password hashing

**API Endpoints:**
```
POST   /api/auth/register        - Đăng ký user mới
POST   /api/auth/login           - Login và nhận JWT token
GET    /api/auth/validate        - Validate JWT token
GET    /api/auth/user/{id}       - Lấy user info by ID
GET    /api/auth/user/username/{username} - Lấy user info by username
GET    /actuator/health          - Health check
```

**Database Schema:**
```sql
CREATE TABLE users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(100) UNIQUE NOT NULL,
  email VARCHAR(255) UNIQUE NOT NULL,
  password VARCHAR(255) NOT NULL,      -- BCrypt hashed
  full_name VARCHAR(255),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

**Security Features:**
- Password hashing: BCrypt (10 rounds)
- JWT token: HS256 algorithm
- Token expiration: 24 hours
- Stateless authentication (no sessions)
- Input validation (Jakarta Validation)
- Global exception handling

**Testing:**
- 12 automated tests (100% pass rate)
- Test script: `scripts/test-auth-service.ps1`
- Covers: register, login, validation, error cases

---

## 🗂️ CÁC FILE MARKDOWN ĐÃ TẠO

### 1. Documentation Files
```
docs/
├── infrastructure.md          ✅ Hướng dẫn infrastructure
│   - Database connections
│   - RabbitMQ setup
│   - Environment variables
│   - Troubleshooting
│
├── phase-1-completed.md       ✅ Báo cáo Phase 1
│   - Infrastructure setup
│   - Shared library details
│   - Validation results
│
└── phase-2-completed.md       ✅ Báo cáo Phase 2
    - Auth Service features
    - API documentation
    - Test results
    - Database schema
```

### 2. Service READMEs
```
services/
├── shared-lib/README.md       ✅ Shared library documentation
│   - Usage examples
│   - API reference
│   - Build instructions
│
└── auth-service/README.md     ✅ Auth service documentation
    - API endpoints
    - Configuration
    - Testing guide
    - Security details
```

### 3. Session Planning
```
.copilot/session-state/.../
└── plan.md                    ✅ Implementation plan
    - 51 tasks breakdown
    - Dependencies graph
    - Architecture overview
    - Success criteria
```

**CHƯA SỬA**: README.md gốc của project (chưa update)

---

## 📝 HƯỚNG DẪN SỬ DỤNG CODE HIỆN TẠI

### Bước 1: Khởi động Infrastructure

```bash
# Bắt đầu databases và RabbitMQ
docker compose up -d auth-db task-db query-db rabbitmq

# Validate infrastructure
.\scripts\validate-infrastructure.ps1
```

### Bước 2: Khởi động Auth Service

**Option 1: Run JAR file**
```bash
cd services\auth-service
java -jar target/auth-service-1.0.0.jar \
  --spring.datasource.url=jdbc:mysql://localhost:3316/auth_db \
  --spring.datasource.username=auth_user \
  --spring.datasource.password=auth_pass
```

**Option 2: Docker Compose** (chưa ready, cần build image trước)
```bash
docker compose up auth-service
```

### Bước 3: Test Auth Service

```bash
# Run automated tests
.\scripts\test-auth-service.ps1

# Hoặc test manual với Postman/VSCode REST Client
# Xem examples trong services/auth-service/README.md
```

### Bước 4: Verify

```bash
# Check service health
curl http://localhost:8080/actuator/health

# Check RabbitMQ
# Browser: http://localhost:15672 (admin/admin)

# Check databases
docker exec microservices-assignment-auth-db-1 \
  mysql -uauth_user -pauth_pass auth_db -e "SELECT * FROM users;"
```

---

## 🎓 KIẾN TRÚC & DESIGN PATTERNS

### Microservices Architecture
- **Mỗi service**: Riêng database, riêng business logic
- **Communication**: REST API + RabbitMQ (event-driven)
- **API Gateway**: Single entry point (chưa implement)

### CQRS Pattern
- **Command side**: Task Service (write operations)
- **Query side**: Query Service (read operations, denormalized)
- **Synchronization**: RabbitMQ events

### Event-Driven Architecture
- **Publisher**: Task Service
- **Broker**: RabbitMQ
- **Subscribers**: Query Service, Notification Service
- **Events**: TASK_CREATED, TASK_ASSIGNED, DEADLINE_WARNING, etc.

### Security
- **JWT**: Stateless authentication
- **BCrypt**: Password hashing
- **Gateway filter**: Token validation (chưa implement)

---

## 🚧 NHỮNG GÌ CẦN LÀM TIẾP

### Phase 3: Board Service (4 tasks)
- Setup Spring Boot project
- Board entity (id, name, owner_id, created_at)
- BoardMember entity (board_id, user_id, role: OWNER/MEMBER)
- CRUD endpoints với role-based authorization
- Add/remove members (OWNER only)

### Phase 4: Task Service - Command Side (7 tasks)
- Setup Spring Boot + RabbitMQ
- Task entity (board_id, title, description, status, priority, assignee_id, deadline)
- Comment entity
- CRUD endpoints
- Status workflow (TODO → IN_PROGRESS → DONE)
- Priority management (LOW, MEDIUM, HIGH)
- RabbitMQ publisher cho events

### Phase 5: Query Service - Read Side (4 tasks)
- Setup Spring Boot + RabbitMQ
- TaskView entity (denormalized)
- RabbitMQ consumer
- Search & filter endpoints

### Phase 6: AI Service (2 tasks)
- Setup Spring Boot
- Gemini API integration (generate task từ description)

### Phase 7: Notification Service (4 tasks)
- Setup Spring Boot + RabbitMQ + Spring Mail
- Email configuration (Gmail SMTP)
- RabbitMQ consumer (TASK_ASSIGNED, DEADLINE_WARNING)
- Cron job cho deadline warnings

### Phase 8: API Gateway (4 tasks)
- Setup Spring Cloud Gateway
- Route configuration
- JWT validation filter
- CORS configuration

### Phase 9: Frontend Integration (7 tasks)
- API client setup
- Login/Register UI
- Board management UI
- Task CRUD UI
- Comment UI
- Search UI
- Priority color coding

### Phase 10: Testing & Documentation (5 tasks)
- Integration testing
- CQRS flow testing
- Email notification testing
- API documentation update
- README finalization

---

## 💡 GỢI Ý CHO BUỔI BÁO CÁO

### Demo Flow (Khi hoàn thành)

1. **Architecture Overview** (5 phút)
   - Microservices diagram
   - CQRS pattern explanation
   - Event-driven flow

2. **Infrastructure** (3 phút)
   - Docker Compose
   - Databases separation
   - RabbitMQ setup

3. **Authentication** (5 phút)
   - Register/Login flow
   - JWT token demo
   - Security features

4. **Board & Task Management** (10 phút)
   - OWNER tạo board, thêm MEMBER
   - MEMBER tạo task, comment
   - Status workflow
   - Priority system

5. **CQRS & Events** (5 phút)
   - Task Service publish event
   - Query Service update read DB
   - Denormalized data demo

6. **AI Integration** (3 phút)
   - Generate task từ description
   - Gemini API demo

7. **Notifications** (4 phút)
   - Email khi assign task
   - Deadline warning demo

8. **Q&A** (5 phút)

### Điểm Mạnh Để Nhấn Mạnh

1. ✅ **Microservices đúng chuẩn**: Mỗi service riêng DB
2. ✅ **CQRS pattern**: Tách read/write rõ ràng
3. ✅ **Event-driven**: Loose coupling giữa services
4. ✅ **Security**: JWT, BCrypt, role-based
5. ✅ **Scalability**: Có thể scale từng service độc lập
6. ✅ **Testing**: Automated tests cho mỗi service
7. ✅ **Docker**: Containerized, dễ deploy

---

## 📞 CONTACT & SUPPORT

Nếu có vấn đề technical:

1. **Check logs**: `docker compose logs <service-name>`
2. **Validate infrastructure**: `.\scripts\validate-infrastructure.ps1`
3. **Test services**: `.\scripts\test-<service>-service.ps1`
4. **Health checks**: `http://localhost:<port>/actuator/health`
5. **RabbitMQ UI**: http://localhost:15672

---

## 🔄 NEXT ACTIONS

**Ưu tiên cao (để có sản phẩm chạy được):**
1. Board Service (Phase 3) - 2-3 giờ
2. Task Service (Phase 4) - 3-4 giờ
3. Query Service (Phase 5) - 2 giờ
4. API Gateway (Phase 8) - 1-2 giờ
5. Frontend basic (Phase 9) - 3-4 giờ

**Ưu tiên trung bình (để đủ điểm):**
6. AI Service (Phase 6) - 1-2 giờ
7. Notification Service (Phase 7) - 2-3 giờ

**Ưu tiên thấp (bonus):**
8. Testing & Polish (Phase 10) - 2 giờ

**Tổng thời gian ước tính**: 16-24 giờ coding

---

**Last Updated**: 2026-04-07  
**Progress**: 8/51 tasks (16%)  
**Status**: Infrastructure ✅ | Auth Service ✅ | Ready for Phase 3
