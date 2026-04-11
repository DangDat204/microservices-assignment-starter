# API Spec (Swagger style, dang Markdown)

Tai lieu nay la ban dac ta API de doi nhin nhanh, tuong tu cach doc Swagger.

## 1) Auth Service

- Base URL: http://localhost:8081
- Base path: /api/auth
- Auth requirement: khong can JWT cho cac endpoint duoi day

### POST /api/auth/register
- Muc dich: dang ky user moi
- Request body
  - username: string, required
  - email: string, required
  - password: string, required
  - fullName: string, optional
- Response 201
  - success: true
  - message: User registered successfully
  - data: token, type, userId, username, email, fullName

### POST /api/auth/login
- Muc dich: dang nhap
- Request body
  - username: string, required
  - password: string, required
- Response 200
  - success: true
  - message: Login successful
  - data: token, type, userId, username, email, fullName

### GET /api/auth/validate
- Muc dich: kiem tra token
- Header
  - Authorization: Bearer <token>
- Response 200 hoac 401

### GET /api/auth/user/{userId}
- Muc dich: lay user theo id
- Response 200

### GET /api/auth/user/username/{username}
- Muc dich: lay user theo username
- Response 200

## 2) Board Service

- Base URL: http://localhost:8082
- Base path: /api/boards
- Auth requirement: can JWT cho toan bo /api/boards

### GET /health
### GET /actuator/health
- Muc dich: health check

### POST /api/boards
- Muc dich: tao board
- Header
  - Authorization: Bearer <token>
- Body
  - name: string, required
- Rule
  - user tao board tro thanh OWNER
- Response 201

### GET /api/boards
- Muc dich: lay board cua user hien tai
- Header
  - Authorization: Bearer <token>
- Response 200

### GET /api/boards/{boardId}
- Muc dich: xem chi tiet board
- Rule
  - chi OWNER/MEMBER duoc xem
- Response 200/403/404

### DELETE /api/boards/{boardId}
- Muc dich: xoa board
- Rule
  - chi OWNER
- Response 200/403/404

### POST /api/boards/{boardId}/members
- Muc dich: them member
- Rule
  - chi OWNER
  - khong duoc add OWNER role qua endpoint nay
- Body
  - userId: long, required
  - role: MEMBER (optional, mac dinh MEMBER)
- Response 201/400/403/404

### DELETE /api/boards/{boardId}/members/{memberUserId}
- Muc dich: xoa member
- Rule
  - chi OWNER
  - khong duoc xoa owner
- Response 200/400/403/404

## 3) Task Service

- Base URL: http://localhost:8083
- Base path: /api/tasks
- Auth requirement: can JWT cho toan bo /api/tasks

### GET /health
### GET /actuator/health
- Muc dich: health check

### POST /api/tasks
- Muc dich: tao task
- Body
  - boardId: long, required
  - title: string, required
  - description: string, optional
  - status: TODO|IN_PROGRESS|DONE, optional (mac dinh TODO)
  - priority: LOW|MEDIUM|HIGH, optional (mac dinh MEDIUM)
  - assigneeId: long, optional
  - deadline: datetime, optional
- Rule
  - phai la member cua board
  - assignee (neu co) phai la member cua board
  - deadline khong duoc trong qua khu
- Response 201/400/403/404

### GET /api/tasks?boardId={boardId}
- Muc dich: list task theo board
- Rule: phai la member cua board
- Response 200/403

### GET /api/tasks/{taskId}
- Muc dich: task detail
- Rule: phai la member cua board
- Response 200/403/404

### PUT /api/tasks/{taskId}
- Muc dich: update task
- Rule: phai la member cua board
- Response 200/400/403/404

### PATCH /api/tasks/{taskId}/status
- Muc dich: doi status
- Body
  - status: TODO|IN_PROGRESS|DONE
- Rule: phai la member cua board
- Response 200/403/404

### DELETE /api/tasks/{taskId}
- Muc dich: xoa task
- Rule: chi OWNER cua board
- Response 200/403/404

### POST /api/tasks/{taskId}/comments
- Muc dich: them comment
- Body
  - content: string, required
- Rule: phai la member cua board
- Response 201/403/404

### GET /api/tasks/{taskId}/comments
- Muc dich: list comment cua task
- Rule: phai la member cua board
- Response 200/403/404

## 4) Event stream hien co (Task publish)

Task Service dang publish vao RabbitMQ:
- task.created
- task.updated
- task.deleted
- task.assigned
- comment.added
- deadline.warning (tu scheduler khi task sap den han)

De dung CQRS, Query Service se consume toi thieu:
- task.created
- task.updated
- task.deleted
- comment.added

## 5) Query Service

- Base URL: http://localhost:8084
- Base path: /api/query/tasks
- Auth requirement: can JWT

### GET /health
### GET /actuator/health
- Muc dich: health check

### GET /api/query/tasks
- Muc dich: list/search read model tasks
- Query params (optional)
  - boardId: long
  - status: string
  - priority: string
  - assigneeId: long
  - keyword: string (search title/description)
- Response 200
  - success: true
  - data: danh sach task read-model

### GET /api/query/tasks/{taskId}
- Muc dich: lay task read-model theo id
- Response 200/404

Ghi chu:
- Query Service dong bo du lieu tu RabbitMQ event do Task Service publish.
