# QUICK START - CHO CHAT MỚI

## 📋 ĐIỀU QUAN TRỌNG NHẤT

**ĐỌC FILE NÀY TRƯỚC:** `Markdown01/DRAFT_README.md`

Nó chứa:
- ✅ Tất cả những gì đã làm
- ✅ So sánh với requirements ban đầu
- ✅ Code structure chi tiết
- ✅ Next steps rõ ràng

## 🗄️ KIỂM TRA TIẾN ĐỘ

### SQL Database (trong session)
```sql
-- Xem tổng quan
SELECT status, COUNT(*) FROM todos GROUP BY status;

-- Xem tasks đã done
SELECT id, title FROM todos WHERE status = 'done';

-- Xem tasks ready để làm tiếp
SELECT t.id, t.title 
FROM todos t
WHERE t.status = 'pending'
AND NOT EXISTS (
    SELECT 1 FROM todo_deps td
    JOIN todos dep ON td.depends_on = dep.id
    WHERE td.todo_id = t.id AND dep.status != 'done'
);
```

## ✅ ĐÃ HOÀN THÀNH (8/51 tasks)

### Phase 1: Infrastructure ✅
- Docker Compose (MySQL x3 + RabbitMQ)
- Shared library (JWT, Events, DTOs)

### Phase 2: Auth Service ✅
- Register, Login, JWT
- User management
- 12 automated tests (100% pass)

## ⏭️ NEXT: PHASE 3 - BOARD SERVICE

### Tasks (4 tasks):
1. `board-project-setup` - Spring Boot project
2. `board-entities` - Board + BoardMember entities
3. `board-crud` - CRUD endpoints
4. `board-member-mgmt` - Add/remove members (role check)

### Yêu cầu:
- OWNER: Tạo/xóa board, add/remove members
- MEMBER: Xem board, không được xóa
- Check role trước khi authorize actions

### Estimated: 2-3 giờ

## 🚀 CÁCH BẮT ĐẦU NHANH

### Bước 1: Verify Infrastructure
```bash
docker compose ps
# Should see: auth-db, task-db, query-db, rabbitmq (all healthy)
```

### Bước 2: Kiểm tra Auth Service
```bash
cd services/auth-service
# Check có file jar không
ls target/auth-service-1.0.0.jar
```

### Bước 3: Đọc DRAFT_README.md
```bash
cat Markdown01/DRAFT_README.md
# Hoặc mở bằng VS Code
```

### Bước 4: Bắt đầu Board Service
```bash
# Tạo folder
mkdir services/board-service

# Start coding từ pom.xml...
```

## 🔑 MẬT KHẨU & PORTS

### Databases
- **Auth DB**: localhost:3316 (auth_user/auth_pass)
- **Task DB**: localhost:3307 (task_user/task_pass)
- **Query DB**: localhost:3308 (query_user/query_pass)

### Services
- **Auth**: http://localhost:8080 (đã có)
- **Board**: http://localhost:8080 (chưa có - cần build)
- **RabbitMQ UI**: http://localhost:15672 (admin/admin)

### JWT
- Secret: `your-super-secret-jwt-key-change-in-production-at-least-256-bits`
- Expiration: 86400000 ms (24h)

## 📁 FILES QUAN TRỌNG

```
Markdown01/
├── DRAFT_README.md           ← ĐỌC FILE NÀY
├── MARKDOWN_FILES.md         ← Index các file md
├── infrastructure.md         ← Setup guide
├── phase-2-completed.md      ← Auth Service details
└── auth-service-README.md    ← Auth API docs

services/
├── shared-lib/               ← Đã build & install
└── auth-service/             ← Đã xong
    └── target/
        └── auth-service-1.0.0.jar

.copilot/session-state/.../
└── plan.md                   ← 51 tasks plan
```

## 🧪 TEST NHANH

### Test Auth Service
```bash
.\scripts\test-auth-service.ps1
# Should see: 12/12 tests passed
```

### Test Infrastructure
```bash
.\scripts\validate-infrastructure.ps1
# Should see: all green checks
```

## 💡 GỢI Ý KHI BẮT ĐẦU CHAT MỚI

### Prompt mẫu:
```
Xin chào! Tôi đang tiếp tục project microservices từ session trước.

1. Hãy đọc file Markdown01/DRAFT_README.md để hiểu context
2. Check SQL todos để biết tiến độ
3. Tôi muốn tiếp tục Phase 3: Board Service

Bạn có thể bắt đầu được không?
```

## ⚠️ LƯU Ý

1. **Không sửa files gốc của giáo viên**:
   - `docs/` folder
   - `README.md`
   - `GETTING_STARTED.md`

2. **Tất cả markdown của tôi** trong `Markdown01/`

3. **SQL database** lưu task progress - đừng xóa

4. **Shared library** đã install trong Maven local - services khác sẽ dùng

5. **Docker containers** đang chạy - giữ nguyên

## 🎯 ROADMAP CÒN LẠI

- [ ] Phase 3: Board Service (4 tasks)
- [ ] Phase 4: Task Service Command (7 tasks)
- [ ] Phase 5: Query Service Read (4 tasks)
- [ ] Phase 6: AI Service (2 tasks)
- [ ] Phase 7: Notification (4 tasks)
- [ ] Phase 8: API Gateway (4 tasks)
- [ ] Phase 9: Frontend (7 tasks)
- [ ] Phase 10: Testing (5 tasks)

**Total**: 43 tasks còn lại (~16-24 giờ)

---

**Good luck!** 🚀
