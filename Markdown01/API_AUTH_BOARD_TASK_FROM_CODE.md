# API tu code that (Auth, Board, Task)

Muc tieu: liet ke endpoint dua tren controller va service hien tai de team test nhanh.

## 1. Auth Service (port 8081)

Base path: /api/auth

- POST /api/auth/register
  - Mo ta: dang ky tai khoan moi
  - Body: username, email, password, fullName
  - Tra ve: token + thong tin user

- POST /api/auth/login
  - Mo ta: dang nhap
  - Body: username, password
  - Tra ve: token + thong tin user

- GET /api/auth/validate
  - Mo ta: validate JWT
  - Header: Authorization: Bearer <token>

- GET /api/auth/user/{userId}
  - Mo ta: lay user theo id

- GET /api/auth/user/username/{username}
  - Mo ta: lay user theo username

Ghi chu security:
- Auth service dang permit /api/auth/** va /actuator/**.

## 2. Board Service (port 8082)

Health:
- GET /health
- GET /actuator/health

Base path: /api/boards

- POST /api/boards
  - Mo ta: tao board
  - Auth: can Bearer token
  - Rule: user tao board se la OWNER

- GET /api/boards
  - Mo ta: lay danh sach board cua user hien tai
  - Auth: can Bearer token

- GET /api/boards/{boardId}
  - Mo ta: xem chi tiet board
  - Auth: can Bearer token
  - Rule: chi OWNER/MEMBER cua board moi xem duoc

- DELETE /api/boards/{boardId}
  - Mo ta: xoa board
  - Auth: can Bearer token
  - Rule: chi OWNER

- POST /api/boards/{boardId}/members
  - Mo ta: them member vao board
  - Auth: can Bearer token
  - Rule: chi OWNER
  - Body: userId, role (mac dinh MEMBER; khong cho OWNER)

- DELETE /api/boards/{boardId}/members/{memberUserId}
  - Mo ta: xoa member khoi board
  - Auth: can Bearer token
  - Rule: chi OWNER, khong duoc xoa owner

## 3. Task Service (port 8083)

Health:
- GET /health
- GET /actuator/health

Base path: /api/tasks

- POST /api/tasks
  - Mo ta: tao task
  - Auth: can Bearer token
  - Rule: phai la member cua board
  - Validate: assignee phai la member; deadline khong duoc trong qua khu

- GET /api/tasks?boardId={boardId}
  - Mo ta: list task theo board
  - Auth: can Bearer token
  - Rule: phai la member cua board

- GET /api/tasks/{taskId}
  - Mo ta: task detail
  - Auth: can Bearer token
  - Rule: phai la member cua board

- PUT /api/tasks/{taskId}
  - Mo ta: update task
  - Auth: can Bearer token
  - Rule: phai la member cua board

- PATCH /api/tasks/{taskId}/status
  - Mo ta: doi status task
  - Auth: can Bearer token
  - Rule: phai la member cua board

- DELETE /api/tasks/{taskId}
  - Mo ta: xoa task
  - Auth: can Bearer token
  - Rule: chi OWNER cua board

- POST /api/tasks/{taskId}/comments
  - Mo ta: them comment
  - Auth: can Bearer token
  - Rule: phai la member cua board

- GET /api/tasks/{taskId}/comments
  - Mo ta: list comment cua task
  - Auth: can Bearer token
  - Rule: phai la member cua board

## 4. Event tu Task Service (RabbitMQ)

Task service dang publish:
- TASK_CREATED
- TASK_UPDATED
- TASK_DELETED
- TASK_ASSIGNED
- COMMENT_ADDED

Day la nen cho CQRS read-side (Query Service) va Notification Service.

## 5. Lenh test nhanh (tham khao)

- Task E2E script:
  - scripts/test-task-service.ps1

- Chay stack toi thieu:
  - docker compose up -d --build auth-db task-db rabbitmq auth-service board-service task-service
