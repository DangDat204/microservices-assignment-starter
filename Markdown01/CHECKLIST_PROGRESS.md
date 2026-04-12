# CHECKLIST PROGRESS - THEO DOI TIEN DO

> Muc tieu: giup ban va cac session sau biet da xong gi, dang o dau, con thieu gi.
> Quy uoc: `[x]` = da xong, `[ ]` = chua xong, `[-]` = dang lam.

## 1. Trang thai hien tai (2026-04-09)

- [x] Infrastructure (Docker Compose + MySQL x3 + RabbitMQ + shared-lib)
- [x] Auth Service (Register/Login/JWT, da test ra Bearer token)
- [x] Board Service da code xong (JWT + OWNER/MEMBER + CRUD board/member), da test runtime basic
- [ ] Cac service con lai chua implement day du

## 2. Checklist bat buoc (pass + diem kha)

- [x] Login / JWT
- [ ] Role OWNER / MEMBER tren Board
  - [ ] OWNER: tao board
  - [ ] OWNER: xoa board
  - [ ] OWNER: them/xoa member
  - [ ] MEMBER: xem board
  - [ ] MEMBER: tao/update task
  - [ ] MEMBER: khong duoc xoa board
- [x] CRUD Task
- [x] Comment vao task
- [ ] Board management
- [ ] Status workflow
- [ ] AI generate task
- [-] CQRS (tach command/query)
- [-] RabbitMQ event flow that su
- [x] Notification email khi duoc assign task
- [x] Search task
- [ ] Priority color tren UI

## 3. Chuc nang them

- [-] Deadline warning (event deadline.warning da co; can chot email end-to-end)

## 4. Service checklist (final architecture)

- [x] 1. Auth Service
- [ ] 2. User Service (co the gop Auth)
- [x] 3. Board Service
- [x] 4. Task Service (Command side - CQRS)
- [x] 5. Query Service (Read side - CQRS) - da tao skeleton + API read/search + consume event
- [ ] 6. AI Service
- [x] 7. RabbitMQ event wiring day du (Task -> Query/Notification da co; enrich assigneeEmail cho TASK_ASSIGNED da xong)
- [-] 8. Notification Service (Email) - TASK_ASSIGNED gui mail duoc; DEADLINE_WARNING con can kich hoat end-to-end
- [x] 9. API Gateway (route + JWT filter co ban)
- [-] 10. Frontend (UI demo toi thieu da co, da sua logic login/register/load board + tao task + kanban view; con polish)

## 5. Event flow can demo

- [x] TASK_ASSIGNED -> Notification Service -> gui email
- [-] DEADLINE_WARNING -> Notification Service -> consume duoc; can chot SMTP + du lieu email that
- [x] Task Service -> RabbitMQ -> Query Service -> cap nhat read DB

## 6. Cong viec tiep theo uu tien cao

1. Chot DEADLINE_WARNING -> Notification Service -> gui email end-to-end (SMTP that)
2. Frontend toi thieu de demo search + priority color [x]
3. [x] Bo sung test script rieng cho Query/Notification (scripts/test-query-notification.ps1)
4. Hoan thien tai lieu demo event flow
5. Hardening Gateway (rate-limit/logging) neu con thoi gian

## 8. Ghi chu test Board Service

- Neu `docker compose up` bao loi port `3307 already allocated`, dang co MySQL khac chiem cong.
- Cach fix nhanh: stop container dang chiem cong 3307, sau do run lai:
  - `docker compose up -d --build task-db board-service`
  - `curl.exe -s http://localhost:8082/health`
  - `curl.exe -s http://localhost:8082/actuator/health`

## 9. Ghi chu Notification Service

- Chay local nen dung port `8086` de tranh trung Gateway (`8080`).
- Da smoke-test consume event `TASK_ASSIGNED` qua RabbitMQ, listener nhan duoc event.
- `/actuator/health` hien `DOWN` neu chua set `MAIL_USERNAME/MAIL_PASSWORD` (mail component), nhung `rabbit` van `UP`.

## 10. Chi tiet da lam sau debug (2026-04-11)

### 10.1 Van de phat hien tu FE

- FE login API goi duoc, status hien `Logged in` nhung panel login/register van hien.
- FE register co luc bao `Failed to fetch`.
- Sau login, FE load boards bi loi `Auth service unavailable`.
- FE chua co form tao task tren giao dien.
- FE hien thi task dang danh sach don, chua theo kieu list/column nhu Trello.

### 10.2 Nguyen nhan goc

- Gateway container uu tien goi upstream theo Docker DNS (`auth-service`, `board-service`, ...), trong khi luc debug BE dang chay local tu IDE -> gay mismatch nguon backend.
- FE chi co flow task list + doi status, chua co flow create task.
- FE chua co logic an panel auth sau khi da co token.
- Query read-model co do tre event, nen co thoi diem tao task xong nhung list query chua len ngay.

### 10.3 Da sua o dau

1. `frontend/src/index.html`
  - Them wrapper `authForms` de an/hien panel dang nhap dang ky theo trang thai auth.
  - Them `createTaskForm` (title, description, priority, status, deadline).
  - Doi khu vuc task sang container kanban (`kanban-board`).

2. `frontend/src/app.js`
  - Sua `setAuthStatus()` de:
    - co token -> an panel login/register, hien logout
    - logout -> hien lai panel login/register
  - Them flow `createTask(payload)` goi `POST /api/tasks`.
  - Them event submit cho `createTaskForm` + validate phai chon board.
  - Them hien thi board dang chon (`selectedBoardMeta`).
  - Render task theo 3 cot: `TODO`, `IN_PROGRESS`, `DONE`.
  - Giu action `Next Status` tren tung card task.
  - Them fallback: neu query service tra rong (khong loc keyword/status) thi doc tam tu `GET /api/tasks?boardId=...` de user thay task ngay.

3. `frontend/src/styles.css`
  - Them style cho `create-task-form`.
  - Them style cho kanban lanes + lane count.
  - Them responsive cho form tao task va kanban tren mobile.

4. `gateway/src/server.js`
  - Them fallback upstream cho tung service:
    - primary: URL trong compose (`http://auth-service:8080`, ...)
    - fallback: `http://host.docker.internal:8081/8082/8083/8084/8085`
  - Them detect upstream reachable truoc khi proxy (thu `/health`, tiep theo `/actuator/health`).
  - Sua validate token theo danh sach auth upstream (khong phu thuoc 1 diem den duy nhat).

5. `services/auth-service/src/main/java/com/taskboard/auth/config/SecurityConfig.java`
  - Bat CORS cho FE origin `http://localhost:3000` va `http://127.0.0.1:3000`.
  - Muc tieu: cho phep FE goi auth endpoint khi fallback sang auth local.

### 10.4 Da verify sau khi sua

- Build/serve frontend container OK (`frontend:3000`).
- Build/serve gateway container OK (`gateway:8080`).
- Test login qua gateway: `GW_LOGIN_OK`.
- Test boards qua gateway voi Bearer token: `GW_BOARDS_OK count=1`.
- Test tao task qua gateway: `CREATE_TASK_OK boardId=1 taskId=5`.
- FE served HTML co du:
  - `createTaskForm=True`
  - `kanban=True`

### 10.5 Trang thai sau debug

- FE da su dung duoc cho demo:
  - login/register
  - load board
  - tao task
  - search task
  - doi status task
  - view task theo kanban columns
- Van de con lai: polish UI + bo sung priority color theo muc priority (hien tai mau tap trung cho status).

## 11. Cap nhat buoi hien tai (2026-04-13)

### 11.1 Board Service + FE invite member

- Board Service da ho tro add member bang `username` (ngoai `userId`) qua `POST /api/boards/{boardId}/members`.
- Board Service goi Auth Service de resolve `username -> userId` truoc khi add member.
- Frontend da refactor tu monolithic `app.js` sang cau truc module (`app/main.js`, `api/`, `features/`, `state/`, `core/`).
- Frontend da co UI `Invite Member` tren panel board va goi API invite theo `username`.

### 11.2 Task Service assignment

- Da bo sung endpoint bulk assign: `PATCH /api/tasks/assignments`.
- Rule da ap dung:
  - Chi OWNER duoc assign hang loat.
  - Assignee phai la member cua board.
  - Tat ca `taskIds` phai thuoc dung board.
- Khi assign thanh cong van publish event `TASK_UPDATED` va `TASK_ASSIGNED` de Query/Notification dong bo.

### 11.3 Deadline warning thong bao owner

- Da enrich event tu Task Service de co them thong tin owner (`ownerId`, `ownerName`, `ownerEmail`).
- Notification Service da gui `DEADLINE_WARNING` cho ca assignee va owner (co de-dup email trung nhau).
- Muc tieu: owner duoc canh bao som neu task sap den han ma chua xong.

### 11.4 Docker Compose

- Da comment service `ai-service` va tham chieu lien quan trong `gateway` de tranh loi build do thieu thu muc service.

## 7. Cach cap nhat file nay sau moi session

1. Danh dau task vua xong tu `[ ]` -> `[x]`.
2. Neu dang lam do dang, chuyen thanh `[-]`.
3. Them 1 dong ngan o cuoi file:
   - `Last update: YYYY-MM-DD - da xong ...`
4. Neu co thay doi scope, cap nhat lai muc 2, 4, 5 ngay tai session do.

---

Last update: 2026-04-10 - Notification da test consume TASK_ASSIGNED thanh cong, da doi mac dinh local port sang 8086 de tranh trung Gateway; con thieu cau hinh SMTP that de mail health UP va chot DEADLINE_WARNING.
Last update: 2026-04-10 - Task Service da them scheduler phat event deadline.warning (co throttle), build pass; tiep theo chot SMTP that va API Gateway.
Last update: 2026-04-10 - API Gateway da co implementation Express proxy + JWT gate, da smoke-test health/proxy/protected route.
Last update: 2026-04-11 - Script test Query/Notification da chay PASS 100% (11/11), xac nhan query read-model sync va notification queue consume duoc.
Last update: 2026-04-11 - FE toi thieu da co (login, boards, query tasks, search, doi status, mau status), docker frontend chay duoc tren :3000.
Last update: 2026-04-11 - Da debug va sua logic FE/Gateway/Auth: an form auth sau login, sua loi load boards `Auth service unavailable`, them tao task tren FE, them kanban board-list task, them fallback query/task va fallback upstream cho gateway, da verify login/load board/create task thanh cong.
Last update: 2026-04-13 - Da bo sung invite member theo username (Board Service + FE), refactor FE theo module, them bulk assign tasks trong Task Service, mo rong DEADLINE_WARNING gui cho owner + assignee, va comment ai-service trong compose de build on dinh.
