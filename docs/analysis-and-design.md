# Analysis and Design — Business Process Automation Solution

> **Mục tiêu**: Phân tích một quy trình kinh doanh cụ thể và thiết kế một giải pháp tự động hóa hướng dịch vụ (SOA/Microservices).
> Phạm vi: Bài tập 4–6 tuần — tập trung vào **một quy trình kinh doanh**, không phải toàn bộ hệ thống.

**References:**
1. *Service-Oriented Architecture: Analysis and Design for Services and Microservices* — Thomas Erl (2nd Edition)
2. *Microservices Patterns: With Examples in Java* — Chris Richardson
3. *Bài tập — Phát triển phần mềm hướng dịch vụ* — Hung Dang (available in Vietnamese)

---

## Part 1 — Problem Statement

### 1.1 Business Process Definition

**Lĩnh vực**: Năng suất hợp tác & Quản lý dự án

**Vấn đề**: Hỗ trợ hợp tác nhóm và quản lý nhiệm vụ cho các nhóm phân tán bằng cách tự động hóa việc tạo, gán, theo dõi và giao tiếp các mục công việc giữa các thành viên nhóm làm việc trên các bảng được chia sẻ.

**Quy trình kinh doanh**: Quản lý nhiệm vụ & Cộng tác
- Người dùng tạo bảng để tổ chức các dự án của họ
- Chủ sở hữu bảng mời các thành viên nhóm để cộng tác
- Các thành viên nhóm tạo, gán và cập nhật nhiệm vụ trên bảng
- Hệ thống theo dõi vòng đời nhiệm vụ (Cần làm → Đang tiến hành → Hoàn thành)
- Các thành viên nhóm thêm bình luận và cộng tác trên các nhiệm vụ
- Hệ thống thông báo cho các thành viên nhóm về các cập nhật nhiệm vụ và bình luận

**Các tác nhân**:
- **Người dùng/Chủ sở hữu bảng**: Tạo bảng, mời thành viên, tạo và gán nhiệm vụ
- **Thành viên nhóm**: Tham gia các bảng, tạo nhiệm vụ, cập nhật trạng thái nhiệm vụ, thêm bình luận
- **Hệ thống**: Xác thực người dùng, quản lý bảng và nhiệm vụ, xuất bản sự kiện, gửi thông báo


**Phạm vi**:
- **Trong phạm vi:**
  - Xác thực người dùng và ủy quyền dựa trên JWT
  - Tạo và quản lý bảng (vai trò OWNER/MEMBER)
  - Các hoạt động CRUD nhiệm vụ và quy trình trạng thái
  - Bình luận nhiệm vụ và tính năng cộng tác
  - Kiến trúc hướng sự kiện cho các cập nhật thời gian thực
  - Dịch vụ truy vấn cho các hoạt động đọc được tối ưu (mô hình CQRS)
  - Thông báo email cho các sự kiện nhiệm vụ

- **Ngoài phạm vi:**
  - Quản lý danh mục dự án nâng cao (biểu đồ Gantt, lập kế hoạch tài nguyên)
  - Đề xuất nhiệm vụ được hỗ trợ bởi AI hoặc tự động hóa
  - Theo dõi và thanh toán ngân sách
  - Theo dõi thời gian và báo cáo
  - Quản lý file đính kèm và tài liệu
  - Ứng dụng di động
  - Thông báo WebSocket thời gian thực

### 1.2 Existing Systems & Integrations

Danh sách các hệ thống, cơ sở dữ liệu hoặc logic cũ liên quan đến quy trình này.

| System/Component | Type | Current Role | Interaction Method |
|------------------|------|--------------|-------------------|
| MySQL Database (Auth DB) | Internal Database | Lưu trữ dữ liệu xác thực người dùng, thông tin đăng nhập, token JWT | Direct JDBC/JPA via Auth Service |
| MySQL Database (Task DB) | Internal Database | Lưu trữ dữ liệu bảng, nhiệm vụ và bình luận | Direct JDBC/JPA via Board/Task Services |
| RabbitMQ Message Broker | Event Bus | Xuất bản và tiêu thụ các sự kiện miền cho mô hình CQRS | AMQP protocol |
| Email Service (SMTP) | External Service | Gửi thông báo email cho các sự kiện nhiệm vụ | RESTful API or SMTP protocol |
| API Gateway | Router | Định tuyến các yêu cầu HTTP đến các microservices phù hợp | HTTP/REST |

### 1.3 Non-Functional Requirements

Các yêu cầu phi chức năng phục vụ làm đầu vào để xác định các dịch vụ tiện ích và ứng viên Microservice ở bước 2.7.

| Requirement    | Description |
|----------------|-------------|
| Performance    | Các hoạt động nhiệm vụ (tạo, cập nhật, xem) phải hoàn thành trong < 500ms. Dịch vụ truy vấn phải xử lý 100+ lần đọc đồng thời mỗi giây. |
| Security       | Xác thực dựa trên JWT cho tất cả các endpoint được bảo vệ. Kiểm tra ủy quyền (vai trò OWNER/MEMBER). Giao tiếp an toàn giữa các dịch vụ thông qua cô lập mạng Docker. |
| Scalability    | Scaling ngang của các dịch vụ Task và Board. Hàng đợi sự kiện RabbitMQ cho xử lý không đồng bộ. Mô hình đọc (Query Service) mở rộng độc lập từ mô hình ghi. |
| Availability   | Mục tiêu uptime 99%. Suy giảm tuyến tính khi các dịch vụ phụ thuộc gặp sự cố. Xuất bản sự kiện vào hàng đợi không nên chặn các phản hồi API. |
| Maintainability | Tách biệt rõ ràng các mối quan tâm (dịch vụ thực thể vs. nhiệm vụ). Ghi nhật ký sự kiện cho dấu vết kiểm toán. Giám sát và kiểm tra sức khỏe cho tất cả các dịch vụ. |

---

## Part 2 — Service-Oriented Analysis

### 2.1 Business Process Decomposition

Phân tích và phân ra quy trình kinh doanh từ 1.1 thành các bước nhỏ. Mỗi bước nhất định diễn cho một hành động kinh doanh hoặc kỹ thuật riêng biệt.

| Step | Activity | Actor | Description | Type |
|------|----------|-------|-------------|------|
| 1 | User Login | System | Người dùng cung cấp thông tin đăng nhập (tên đăng nhập, mật khẩu) | [AUTHENTICATE] |
| 2 | Validate Credentials | Auth Service | Xác minh thông tin đăng nhập người dùng so với cơ sở dữ liệu, trả về token JWT | ✅ |
| 3 | Store/Cache JWT Token | Client | Khách hàng lưu token địa phương cho các yêu cầu tiếp theo | [CLIENT_SIDE] |
| 4 | Create Board | User | Người dùng đã xác thực bắt đầu tạo bảng với tên | [USER_ACTION] |
| 5 | Validate Board Owner | Board Service | Xác nhận người dùng đã xác thực và có quyền tạo bảng | ✅ |
| 6 | Create Board Record | Board Service | Chèn bảng vào cơ sở dữ liệu, đặt người dùng làm OWNER | ✅ |
| 7 | Retrieve Board Details | User | Người dùng yêu cầu xem thông tin bảng | [USER_ACTION] |
| 8 | Validate Board Access | Board Service | Xác minh người dùng là OWNER hoặc MEMBER của bảng | ✅ |
| 9 | Return Board Data | Board Service | Lấy và trả về chi tiết bảng với danh sách thành viên | ✅ |
| 10 | Invite Team Member | Board Owner | Chủ sở hữu chọn người dùng để thêm làm MEMBER | [USER_ACTION] |
| 11 | Validate Member Addition | Board Service | Kiểm tra người dùng có tồn tại, chưa là thành viên | ✅ |
| 12 | Add Member to Board | Board Service | Chèn bản ghi thành viên, gửi sự kiện | ✅ |
| 13 | Create Task | Team Member | OWNER/MEMBER tạo nhiệm vụ trên bảng với tiêu đề, mô tả | [USER_ACTION] |
| 14 | Validate Task Creation | Task Service | Xác minh người dùng là thành viên của bảng, bảng tồn tại | ✅ |
| 15 | Create Task Record | Task Service | Chèn nhiệm vụ vào cơ sở dữ liệu, đặt người tạo làm chủ nhân | ✅ |
| 16 | Publish Task Created Event | Task Service | Phát hành sự kiện TASK_CREATED đến RabbitMQ | ✅ |
| 17 | Update Task Status | Team Member | OWNER/MEMBER thay đổi trạng thái nhiệm vụ (Cần làm → Đang xử lý → Hoàn thành) | [USER_ACTION] |
| 18 | Validate Status Transition | Task Service | Xác minh người dùng là thành viên của bảng, nhiệm vụ tồn tại | ✅ |
| 19 | Update Status Record | Task Service | Cập nhật trạng thái nhiệm vụ trong cơ sở dữ liệu | ✅ |
| 20 | Publish Task Updated Event | Task Service | Phát hành sự kiện TASK_UPDATED đến RabbitMQ | ✅ |
| 21 | Add Comment to Task | Team Member | OWNER/MEMBER thêm bình luận trên nhiệm vụ | [USER_ACTION] |
| 22 | Validate Comment Creation | Task Service | Xác minh người dùng là thành viên của bảng, nhiệm vụ tồn tại | ✅ |
| 23 | Create Comment Record | Task Service | Chèn bình luận vào cơ sở dữ liệu với dấu giờ | ✅ |
| 24 | Publish Comment Added Event | Task Service | Phát hành sự kiện COMMENT_ADDED đến RabbitMQ | ✅ |
| 25 | Consume Task Events | Query Service | Đăng ký nhận sự kiện nhiệm vụ RabbitMQ | ✅ |
| 26 | Update Read Model | Query Service | Cập nhật dữ liệu nhiệm vụ phi chuẩn hóa trong cơ sở dữ liệu truy vấn cho đọc nhanh | ✅ |
| 27 | Query Task List | User | Người dùng yêu cầu danh sách nhiệm vụ được lọc/sắp xếp | [USER_ACTION] |
| 28 | Retrieve from Read Model | Query Service | Lấy danh sách nhiệm vụ tối ưu hóa từ cơ sở dữ liệu truy vấn | ✅ |
| 29 | Return Task List | Query Service | Trả về kết quả nhiệm vụ được phân trang, lọc | ✅ |
| 30 | Delete Task | Board Owner | OWNER xoá nhiệm vụ (MEMBER không thể xoá) | [USER_ACTION] |
| 31 | Validate Deletion Permission | Task Service | Xác minh người dùng là OWNER của nhiệm vụ hoặc bảng | ✅ |
| 32 | Delete Task Record | Task Service | Đánh dấu nhiệm vụ đã xoá hoặc xoá khỏi cơ sở dữ liệu | ✅ |
| 33 | Publish Task Deleted Event | Task Service | Phát hành sự kiện TASK_DELETED đến RabbitMQ | ✅ |

### 2.2 Unsuitable Actions

Các hành động được đánh dấu là [UNSUITABLE] hoặc [CLIENT_SIDE] hoặc [USER_ACTION] không phù hợp cho đóng gói dịch vụ backend:
- **[USER_ACTION]**: Tương tác giao diện/lập trình bề, được xử lý bởi frontend
- **[CLIENT_SIDE]**: Logic phía khách, không phải logic kinh doanh backend
- **[AUTHENTICATE]**: Được xử lý bởi Auth Service, không lặp lại trong các dịch vụ khác

### 2.3 Entity Service Candidates

Xác định các thực thể kinh doanh và nhóm các hành động tái sử dụng (agnostic) vào Entity Service Candidates.

| Entity | Service Candidate | Agnostic Actions | Justification |
|--------|-------------------|-----------------|---------------|
| User | **Auth Service** | Xác thực thông tin đăng nhập, cấp/xác minh token JWT, lưu trữ thông tin người dùng | Tái sử dụng được trên tất cả các dịch vụ cho xác thực & phân quyền |
| Board | **Board Service** | Tạo bảng, lấy chi tiết bảng, thêm/xoá thành viên, xác thực truy cập bảng | Quản lý CRUD bảng và thành viên là cụ thể (agnostic đối với nhiệm vụ) |
| Task | **Task Service** | Tạo nhiệm vụ, lấy chi tiết nhiệm vụ, cập nhật nhiệm vụ, xác thực truy cập nhiệm vụ | Các hoạt động CRUD nhiệm vụ có thể tái sử dụng bởi bất kỳ quy trình nào liên quan đến nhiệm vụ |

**Entity Service Diagram:**
```plaintext
┌──────────────────┐
│  Auth Service    │  (Agnostic: Xác thực người dùng)
└──────────────────┘
         ▲
         │ (Xác thực JWT)
         │
┌──────────────────────────────────────────────┐
│  Board Service                     │  Task Service       │
│  - Tạo/Xoá Bảng            │  - Tạo/Cập nhật/Xoá Nhiệm vụ     │
│  - Thêm/Xoá Thành viên             │  - Cập nhật Trạng thái & Bình luận Nhiệm vụ │
│  - Lấy Chi tiết Bảng         │  - Lấy Chi tiết Nhiệm vụ         │
└──────────────────────────────────────────────┘
```

### 2.4 Task Service Candidate

Xác định các hành động riêng biệt (non-agnostic) phối hợp nhiều dịch vụ thực thể.

| Non-agnostic Action | Task Service Candidate | Justification |
|---------------------|----------------------|---------------|
| Orchestrate board and task operations workflow | **Enrollment Orchestration** (implicit in gateway) | Phối hợp tạo bảng → thêm thành viên → tạo nhiệm vụ, riêng biệt cho quy trình kinh doanh này |
| Coordinate task assignment and notifications | **Task Management Workflow** | Quản lý vòng đời trạng thái nhiệm vụ và phát hành sự kiện cho thông báo nhóm |

### 2.5 REST Resources Mapping

Ánh xạ các thực thể/quy trình tới các tài nguyên URI REST theo quy ước RESTful.

| Entity / Process | Resource URI | Description |
|------------------|--------------|-------------|
| User Authentication | `/auth/login` | Endpoint đăng nhập người dùng |
| User Verification | `/auth/validate` | Xác minh tính hợp lệ của token JWT |
| User Profile | `/users/{userId}` | Lấy thông tin người dùng |
| Boards | `/api/boards` | Lấy hoặc tạo bảng |
| Board Details | `/api/boards/{boardId}` | Lấy bảng cụ thể, cập nhật, hoặc xoá |
| Board Members | `/api/boards/{boardId}/members` | Thêm hoặc liệt kê thành viên |
| Board Member Detail | `/api/boards/{boardId}/members/{memberId}` | Xoá thành viên |
| Tasks | `/api/tasks` | Liệt kê hoặc tạo nhiệm vụ |
| Task Details | `/api/tasks/{taskId}` | Lấy, cập nhật, hoặc xoá nhiệm vụ cụ thể |
| Task Status | `/api/tasks/{taskId}/status` | Cập nhật trạng thái nhiệm vụ (máy trạng thái) |
| Task Comments | `/api/tasks/{taskId}/comments` | Thêm hoặc liệt kê bình luận trên nhiệm vụ |
| Query Tasks | `/api/query/tasks` | Truy vấn/lọc nhiệm vụ (mô hình đọc) |

### 2.6 HTTP Methods for Resources

| Resource | GET | POST | PUT | DELETE | PATCH |
|----------|-----|------|-----|--------|-------|
| `/auth/login` | — | ✅ Xác thực | — | — | — |
| `/auth/validate` | — | ✅ Xác minh token | — | — | — |
| `/api/boards` | ✅ Liệt kê bảng | ✅ Tạo bảng | — | — | — |
| `/api/boards/{id}` | ✅ Lấy chi tiết | — | ✅ Cập nhật | ✅ Xoá | — |
| `/api/boards/{id}/members` | — | ✅ Thêm thành viên | — | — | — |
| `/api/boards/{id}/members/{uid}` | — | — | — | ✅ Xoá | — |
| `/api/tasks` | ✅ Liệt kê nhiệm vụ | ✅ Tạo nhiệm vụ | — | — | — |
| `/api/tasks/{id}` | ✅ Lấy chi tiết | — | ✅ Cập nhật | ✅ Xoá | — |
| `/api/tasks/{id}/status` | — | — | — | — | ✅ Cập nhật trạng thái |
| `/api/tasks/{id}/comments` | ✅ Liệt kê bình luận | ✅ Thêm bình luận | — | — | — |
| `/api/query/tasks` | ✅ Truy vấn & lọc | — | — | — | — |
| `/health` | ✅ Kiểm tra sức khỏe | — | — | — | — |

### 2.7 Utility Services & Microservice Candidates

Dựa trên Các Yêu Cầu Phi Chức Năng (1.3), xác định các dịch vụ ngang hàng hoặc tự trị.

| Candidate | Type | Justification | Non-Functional Impact |
|-----------|------|---------------|--------------------|
| **Auth Service** | Utility | Xác thực token JWT, quản lý thông tin đăng nhập người dùng - sử dụng bởi tất cả các dịch vụ | Bảo mật: Xác thực/Phân quyền trên toàn hệ thống |
| **Notification Service** | Utility | Thông báo email cho các sự kiện nhiệm vụ - tách biệt mối quan tâm kỹ thuật | Khả năng mở rộng: Xử lý bất đồng bộ, không chặn các hoạt động nhiệm vụ |
| **Query Service** | Microservice | Duy trì mô hình đọc phi chuẩn hóa từ các sự kiện RabbitMQ (mô hình CQRS) | Hiệu suất: Các hoạt động đọc mở rộng độc lập, 100+ chỉ/giây |
| **API Gateway** | Infrastructure | Định tuyến yêu cầu, quản lý các mối quan tâm xuyên suốt (rate limits, logging) | Có sẵn: Điểm vào duy nhất, lọc yêu cầu |
| **Event Bus (RabbitMQ)** | Infrastructure | Giao tiếp bất đồng bộ cho các sự kiện miền, cách ly các dịch vụ | Khả năng mở rộng: Bật xử lý bất đồng bộ, liên kết lỏng |

### 2.8 Service Composition & Interaction

Biểu đồ tuần tự hiển thị cách các dịch vụ cộng tác để hoàn thành các quy trình chính.

![SequenceDiagram](./asset/sequenceDiagram.png)

---

## Part 3 — Service-Oriented Design

### 3.1 Uniform Contracts (OpenAPI Specifications)

#### **Auth Service**

**Mục đích**: Xác thực và quản lý token JWT, tạo tài khoản người dùng

| Endpoint | Method | Description | Auth | Request | Response | Status Codes |
|----------|--------|-------------|------|---------|----------|---------------|
| `/health` | GET | Kiểm tra sức khỏe dịch vụ | — | — | `{"status": "ok"}` | 200 |
| `/api/auth/register` | POST | Đăng ký tài khoản người dùng mới | — | `{username, password, email, fullName}` | `{token, userId, email}` | 201, 400 |
| `/api/auth/login` | POST | Đăng nhập người dùng với thông tin | — | `{username, password}` | `{token, userId, email}` | 200, 400, 401 |
| `/api/auth/validate` | GET | Xác minh token JWT từ header | Bearer JWT | — | `{valid: true, userId, email}` | 200, 401 |
| `/api/auth/user/{userId}` | GET | Lấy thông tin người dùng theo ID | JWT | — | `{id, username, email, fullName}` | 200, 401, 404 |
| `/api/auth/user/username/{username}` | GET | Lấy thông tin người dùng theo username | JWT | — | `{id, username, email, fullName}` | 200, 401, 404 |
| `/actuator/health` | GET | Spring Boot health actuator | — | — | Chi tiết sức khỏe | 200 |

**Request/Response Examples:**

```json
// POST /api/auth/register
{
  "username": "john.doe",
  "password": "securePass123",
  "email": "john.doe@example.com",
  "fullName": "John Doe"
}

// Phản hồi 201
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": 1,
  "email": "john.doe@example.com"
}

// POST /api/auth/login
{
  "username": "john.doe",
  "password": "securePass123"
}

// Phản hồi 200
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": 1,
  "email": "john.doe@example.com"
}

// GET /api/auth/validate
// Header: Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...

// Phản hồi 200
{
  "valid": true,
  "userId": 1,
  "email": "john.doe@example.com"
}

// GET /api/auth/user/1
// Header: Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...

// Phản hồi 200
{
  "id": 1,
  "username": "john.doe",
  "email": "john.doe@example.com",
  "fullName": "John Doe"
}
```

---

#### **Board Service**

**Mục đích**: Tạo bảng, quản lý và phân quyền thành viên

| Endpoint | Method | Description | Auth | Response | Status Codes |
|----------|--------|-------------|------|----------|--------------|
| `/health` | GET | Kiểm tra sức khỏe dịch vụ | — | `{"status": "ok"}` | 200 |
| `/api/boards` | POST | Tạo bảng mới | JWT | `{boardId, name, ownerId, createdAt}` | 201, 400, 401 |
| `/api/boards` | GET | Lấy các bảng của người dùng (OWNER/MEMBER) | JWT | `[{boardId, name, ownerId, memberCount}]` | 200, 401 |
| `/api/boards/{boardId}` | GET | Lấy chi tiết bảng (OWNER/MEMBER) | JWT | Đối tượng bảng với thành viên | 200, 401, 403, 404 |
| `/api/boards/{boardId}` | DELETE | Xoá bảng (chỉ OWNER) | JWT | `{success: true}` | 200, 401, 403, 404 |
| `/api/boards/{boardId}/members` | POST | Thêm thành viên vào bảng (OWNER) | JWT | `{memberId, userId, boardId, role}` | 201, 400, 401, 403 |
| `/api/boards/{boardId}/members/{memberId}` | DELETE | Xoá thành viên (OWNER) | JWT | `{success: true}` | 200, 401, 403, 404 |
| `/actuator/health` | GET | Spring Boot health | — | Chi tiết sức khỏe | 200 |

**Request/Response Examples:**

```json
// POST /api/boards
{
  "name": "Q1 Phát hành Sản phẩm"
}

// Phản hồi 201
{
  "boardId": 42,
  "name": "Q1 Phát hành Sản phẩm",
  "ownerId": 1,
  "createdAt": "2026-04-12T10:00:00Z"
}

// POST /api/boards/42/members
{
  "userId": 2,
  "role": "MEMBER"
}

// Phản hồi 201
{
  "memberId": 101,
  "userId": 2,
  "boardId": 42,
  "role": "MEMBER"
}
```

---

#### **Task Service**

**Mục đích**: CRUD nhiệm vụ, quy trình trạng thái, gán nhiệm vụ, bình luận và xuất bản sự kiện

| Endpoint | Method | Description | Auth | Response | Status Codes |
|----------|--------|-------------|------|----------|--------------|
| `/health` | GET | Kiểm tra sức khỏe dịch vụ | — | `{"status": "ok"}` | 200 |
| `/api/tasks` | POST | Tạo nhiệm vụ trên bảng | JWT | `{taskId, boardId, title, status, createdBy}` | 201, 400, 401, 403 |
| `/api/tasks` | GET | Liệt kê nhiệm vụ theo boardId | JWT | `[{taskId, title, status, assignee}]` | 200, 401, 400 |
| `/api/tasks/{taskId}` | GET | Lấy chi tiết nhiệm vụ | JWT | Đối tượng nhiệm vụ đầy đủ | 200, 401, 403, 404 |
| `/api/tasks/{taskId}` | PUT | Cập nhật nhiệm vụ (MEMBER) | JWT | Nhiệm vụ đã cập nhật | 200, 400, 401, 403, 404 |
| `/api/tasks/{taskId}` | DELETE | Xoá nhiệm vụ (chỉ OWNER) | JWT | `{success: true}` | 200, 401, 403, 404 |
| `/api/tasks/{taskId}/status` | PATCH | Cập nhật trạng thái nhiệm vụ | JWT | Nhiệm vụ đã cập nhật | 200, 400, 401, 403, 404 |
| `/api/tasks/assignments` | PATCH | Gán một hoặc nhiều nhiệm vụ cho thành viên (OWNER) | JWT | `{success: true}` | 200, 400, 401, 403 |
| `/api/tasks/{taskId}/comments` | POST | Thêm bình luận trên nhiệm vụ | JWT | `{commentId, taskId, content, author}` | 201, 400, 401, 403 |
| `/api/tasks/{taskId}/comments` | GET | Liệt kê bình luận nhiệm vụ | JWT | `[{commentId, content, author, createdAt}]` | 200, 401, 403 |
| `/actuator/health` | GET | Spring health | — | Chi tiết sức khỏe | 200 |

**Request/Response Examples:**

```json
// POST /api/tasks
{
  "boardId": 42,
  "title": "Thực hiện bảng điều khiển người dùng",
  "description": "Tạo giao diện đáp ứng",
  "assigneeId": 3,
  "priority": "HIGH",
  "deadline": "2026-04-20T23:59:59Z"
}

// Phản hồi 201
{
  "taskId": 1001,
  "boardId": 42,
  "title": "Thực hiện bảng điều khiển người dùng",
  "description": "Tạo giao diện đáp ứng",
  "status": "TODO",
  "priority": "HIGH",
  "assigneeId": 3,
  "deadline": "2026-04-20T23:59:59Z",
  "createdBy": 1,
  "createdAt": "2026-04-12T10:15:00Z"
}

// PATCH /api/tasks/1001/status
{
  "status": "IN_PROGRESS"
}

// PATCH /api/tasks/assignments
{
  "boardId": 42,
  "assigneeId": 3,
  "taskIds": [1001, 1002, 1003]
}

// Phản hồi 200
{
  "success": true
}

// POST /api/tasks/1001/comments
{
  "content": "Đã bắt đầu làm việc trên nhiệm vụ này"
}

// Phản hồi 201
{
  "commentId": 5001,
  "taskId": 1001,
  "content": "Đã bắt đầu làm việc trên nhiệm vụ này",
  "author": 3,
  "createdAt": "2026-04-12T10:20:00Z"
}
```

---

#### **Query Service**

**Mục đích**: Truy vấn phía đọc CQRS với dữ liệu phi chuẩn hóa tối ưu

| Endpoint | Method | Description | Auth | Response | Status Codes |
|----------|--------|-------------|------|----------|--------------|
| `/health` | GET | Kiểm tra sức khỏe dịch vụ | — | `{"status": "ok"}` | 200 |
| `/api/query/tasks` | GET | Truy vấn/lọc nhiệm vụ (mô hình đọc) | JWT | `[{taskId, title, status, priority, board, assignee}]` | 200, 400, 401 |
| `/api/query/tasks/{taskId}` | GET | Lấy nhiệm vụ từ mô hình đọc | JWT | Nhiệm vụ phi chuẩn hóa | 200, 401, 404 |
| `/actuator/health` | GET | Spring Boot health | — | Chi tiết sức khỏe | 200 |

**Tham số truy vấn cho `/api/query/tasks`:**
- `boardId` (tùy chọn): Lọc nhiệm vụ theo bảng
- `status` (tùy chọn): Lọc theo trạng thái (TODO, IN_PROGRESS, DONE)
- `priority` (tùy chọn): Lọc theo mức ưu tiên (LOW, MEDIUM, HIGH)
- `assigneeId` (tùy chọn): Lọc theo người được gán
- `keyword` (tùy chọn): Tìm kiếm theo tiêu đề/mô tả

**Request/Response Example:**

```json
// GET /api/query/tasks?boardId=42&status=IN_PROGRESS&priority=HIGH&keyword=bảng
// Header: Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
// Phản hồi 200
[
  {
    "taskId": 1001,
    "title": "Thực hiện bảng điều khiển người dùng",
    "description": "Tạo giao diện đáp ứng",
    "status": "IN_PROGRESS",
    "priority": "HIGH",
    "boardId": 42,
    "createdAt": "2026-04-12T10:15:00Z",
    "deadline": "2026-04-20T23:59:59Z",
    "assignee": {
      "userId": 3,
      "username": "alice",
      "email": "alice@example.com"
    },
    "comments": 5,
    "updatedAt": "2026-04-12T10:30:00Z"
  }
]
```

---

#### **Notification Service**

**Mục đích**: Tiêu thụ sự kiện nhiệm vụ từ RabbitMQ và gửi thông báo email cho các sự kiện thực sự

| Endpoint | Method | Description | Auth | Response | Status Codes |
|----------|--------|-------------|------|----------|--------------|
| `/health` | GET | Kiểm tra sức khỏe dịch vụ | — | `{"status": "ok"}` | 200 |
| `/actuator/health` | GET | Spring Boot health actuator | — | Chi tiết sức khỏe | 200 |

**Mô tả chức năng:**

Notification Service là một **event consumer service** (không có REST endpoints cho client direct calls):
- **Tiêu thụ sự kiện**: Đắng ký nhận sự kiện từ RabbitMQ queues
- **Xử lý bất đồng bộ**: Xử lý `TASK_ASSIGNED` và `COMMENT_ADDED` events
- **Gửi thông báo**: 
  - Email cho `TASK_ASSIGNED` event (Thông báo người được gán nhiệm vụ)
  - Email cho `DEADLINE_WARNING` event (Cảnh báo deadline sắp hết hạn - tương lai)
  - Log payload cho demo/testing
- **Độc lập**: Tách biệt khỏi Task Service, không ảnh hưởng đến hiệu suất ghi nhiệm vụ

**Consumption:**

| Event | Source | Payload | Action |
|-------|--------|---------|--------|
| `TASK_ASSIGNED` | Task Service | `{taskId, assigneeId, assigneeName, assigneeEmail, boardId}` | Gửi email thông báo gán nhiệm vụ |
| `COMMENT_ADDED` | Task Service | `{taskId, commentId, authorId, content, createdAt}` | Ghi log (tương lai: gửi email) |
| `DEADLINE_WARNING` | (Tương lai) | `{taskId, deadline}` | Gửi email cảnh báo deadline |

**Ví dụ Email Template:**

```
Subject: Bạn vừa được gán nhiệm vụ "{taskTitle}" trên bảng "{boardName}"

Xin chào {assigneeName},

Bạn vừa được gán nhiệm vụ:
- Tiêu đề: {taskTitle}
- Mô tả: {taskDescription}
- Độc: {priority}
- Deadline: {deadline}
- Bảng: {boardName}
- Người gán: {createdByName}

Vui lòng đăng nhập vào hệ thống để xem chi tiết và cập nhật trạng thái.

---
Đây là email tự động, vui lòng không trả lời email này.
```

---

### 3.2 Service Logic Design

Các luồng xử lý nội bộ dịch vụ sử dụng các biểu đồ hoạt động PlantUML.

#### **Auth Service Logic**

![AuthenticationService](./asset/auth-service-logic.png)

#### **Board Service Logic**

![BoardService](./asset/board-service-logic.png)

#### **Board Service - Add Member Logic**

![AddMemberLogic](./asset/add-member-logic.png)

#### **Task Service Logic - Create Task**

![Create Task](./asset/create-task.png)

#### **Task Service Logic - Update Task Status**

![Update Task Status](./asset/update-task-status.png)

#### **Query Service Logic - Event Processing**

![Query Service Logic](./asset/queryService-logic.png)

#### **Query Service Logic - Query Tasks**

![Query Tasks](./asset/queryTask.png)

#### **Notification Service**

![Notification Service](./asset/notification-service.png)

### 3.3 Event Publish/Subscribe Model

Các sự kiện được xuất bản tới RabbitMQ để xử lý bất đồng bộ:

Các sự kiện được phát hành bởi Task Service qua RabbitMQ để xử lý bất đồng bộ:

| Event | Publisher | Consumer | Payload |
|-------|-----------|----------|---------|
| `TASK_CREATED` | Task Service | Query Service | `{taskId, boardId, title, status, priority, createdBy, createdAt, deadline}` |
| `TASK_UPDATED` | Task Service | Query Service | `{taskId, boardId, title, description, status, priority, updatedAt, deadline}` |
| `TASK_DELETED` | Task Service | Query Service | `{taskId, boardId, deletedAt}` |
| `TASK_ASSIGNED` | Task Service | Notification Service | `{taskId, assigneeId, assigneeName, assigneeEmail, boardId}` |
| `COMMENT_ADDED` | Task Service | Query Service, Notification Service | `{taskId, commentId, authorId, content, createdAt}` |

---

### 3.4 Authorization Model

Quản lý truy cập dựa trên vai trò (RBAC) cho các hoạt động bảng và nhiệm vụ:

| Resource | Owner | Member | Non-member | Admin |
|----------|-------|--------|------------|-------|
| Xem bảng | ✅ | ✅ | ❌ | ✅ |
| Tạo bảng | ✅ | — | — | ✅ |
| Xoá bảng | ✅ | — | — | ✅ |
| Thêm/xoá thành viên | ✅ | — | — | ✅ |
| Tạo nhiệm vụ | ✅ | ✅ | ❌ | ✅ |
| Cập nhật nhiệm vụ | ✅ | ✅ | ❌ | ✅ |
| Xoá nhiệm vụ | ✅ | — | — | ✅ |
| Cập nhật trạng thái nhiệm vụ | ✅ | ✅ | ❌ | ✅ |
| Thêm bình luận | ✅ | ✅ | ❌ | ✅ |
| Truy vấn nhiệm vụ | ✅ | ✅ | ❌ | ✅ |

---

### 3.5 Data Flow Diagrams

#### Complete Task Creation Flow

![Complete Task Creation Flow](./asset/completeTask.png)

---

## Summary

Phân tích này trình bày một **Hệ thống Quản lý Bảng Kanban** sử dụng:

- **Mô hình Kiến trúc**: Microservices với hướng sự kiện (CQRS)
- **Giao tiếp**:
  - Đồng bộ: HTTP/REST giữa các dịch vụ qua API Gateway
  - Bất đồng bộ: RabbitMQ pub/sub cho các sự kiện miền
- **Cô lập Dữ liệu**: Cơ sở dữ liệu trên mỗi dịch vụ (Auth DB, Task DB)
- **Khả năng Mở rộng**: Query Service mở rộng độc lập qua mô hình đọc hướng sự kiện
- **Bảo mật**: Xác thực JWT với phân quyền dựa trên vai trò (OWNER/MEMBER)
- **Khả phục hồi**: Hàng đợi sự kiện đảm bảo tính nhất quán cuối cùng; các lỗi dịch vụ không mất dữ liệu