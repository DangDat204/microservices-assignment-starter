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
- [ ] Search task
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
- [-] 10. Frontend (UI demo toi thieu da co, can polish)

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
