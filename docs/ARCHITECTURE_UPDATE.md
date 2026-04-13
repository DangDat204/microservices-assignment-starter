# Architecture Update — Missing Sections

This document contains the missing sections that should be added to architecture.md

## 5.5 Health Checks & Monitoring

Tất cả các service expose health check endpoint:
```bash
curl http://localhost:8080/health
curl http://localhost:8081/health
curl http://localhost:8082/health
curl http://localhost:8083/health
curl http://localhost:8084/health
curl http://localhost:8085/health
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

## 5.6 Network Isolation

```
Docker Network: app-network
├─ Frontend (3000)
├─ Gateway (8080) — Xác thực, định tuyến, rate limiting
├─ Auth Service (8081) — Xác thực, register, lấy user profile
├─ Board Service (8082) — Quản lý bảng và thành viên
├─ Task Service (8083) — CRUD task, gán nhiệm vụ (batch), phát hành sự kiện
├─ Query Service (8084) — Truy vấn read-model với priority/deadline filters
├─ Notification Service (8085) — Consumer cho TASK_ASSIGNED & DEADLINE_WARNING events
├─ RabbitMQ (5672 AMQP, 15672 UI)
├─ MySQL Auth DB (3306)
├─ MySQL Task DB (3307)
└─ MySQL Query DB (3308)

Service discovery qua DNS:
- auth-service:8080
- board-service:8080
- task-service:8080
- query-service:8080
- notification-service:8080
- rabbitmq:5672
```
