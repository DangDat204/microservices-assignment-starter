# Infrastructure Documentation

## Docker Compose Services

### Databases

**Auth Database** (`auth-db`)
- Image: `mysql:8.0`
- Port: `3306` (mapped to host `3306`)
- Database: `auth_db`
- User: `auth_user`
- Used by: Auth Service

**Task Database** (`task-db`)
- Image: `mysql:8.0`
- Port: `3306` (mapped to host `3307`)
- Database: `task_db`
- User: `task_user`
- Used by: Task Service (Write side), Board Service, Notification Service

**Query Database** (`query-db`)
- Image: `mysql:8.0`
- Port: `3306` (mapped to host `3308`)
- Database: `query_db`
- User: `query_user`
- Used by: Query Service (Read side)

### Message Broker

**RabbitMQ** (`rabbitmq`)
- Image: `rabbitmq:3.13-management-alpine`
- AMQP Port: `5672`
- Management UI: `http://localhost:15672`
- Default credentials: `admin/admin`
- Used for event-driven communication between services

### Networks

**app-network**
- Type: bridge
- All services are connected to this network
- Services can communicate using service names (e.g., `http://auth-service:8080`)

### Volumes

- `auth-db-data`: Persists Auth database
- `task-db-data`: Persists Task database
- `query-db-data`: Persists Query database
- `rabbitmq-data`: Persists RabbitMQ messages and configuration

## Service Ports

| Service | Internal Port | External Port |
|---------|--------------|---------------|
| Frontend | 3000 | 3000 |
| Gateway | 8080 | 8080 |
| Auth Service | 8080 | 8081 |
| Board Service | 8080 | 8082 |
| Task Service | 8080 | 8083 |
| Query Service | 8080 | 8084 |
| AI Service | 8080 | 8085 |
| Notification Service | 8080 | 8086 |
| Auth DB | 3306 | 3316 |
| Task DB | 3306 | 3307 |
| Query DB | 3306 | 3308 |
| RabbitMQ | 5672 | 5672 |
| RabbitMQ Management | 15672 | 15672 |

## Health Checks

All services expose health check endpoints:
- Path: `/actuator/health`
- Interval: 30s
- Timeout: 10s
- Retries: 3
- Start period: 40s

Databases use `mysqladmin ping` for health checks.
RabbitMQ uses `rabbitmq-diagnostics ping`.

## Environment Variables

See `.env.example` for all available environment variables.

Key variables:
- `JWT_SECRET`: Secret key for JWT signing (minimum 256 bits)
- `MYSQL_ROOT_PASSWORD`: Root password for all MySQL databases
- `RABBITMQ_USER` / `RABBITMQ_PASSWORD`: RabbitMQ credentials
- `MAIL_USERNAME` / `MAIL_PASSWORD`: Gmail SMTP credentials
- `GEMINI_API_KEY`: Google Gemini API key

## Starting the Infrastructure

```bash
# Start all services
docker compose up --build

# Start in detached mode
docker compose up -d --build

# Start specific services
docker compose up auth-db task-db query-db rabbitmq

# View logs
docker compose logs -f

# Stop all services
docker compose down

# Stop and remove volumes
docker compose down -v
```

## Accessing Services

- **Frontend**: http://localhost:3000
- **API Gateway**: http://localhost:8080
- **RabbitMQ Management**: http://localhost:15672 (admin/admin)
- **Auth Service**: http://localhost:8081/actuator/health
- **Board Service**: http://localhost:8082/actuator/health
- **Task Service**: http://localhost:8083/actuator/health
- **Query Service**: http://localhost:8084/actuator/health
- **AI Service**: http://localhost:8085/actuator/health
- **Notification Service**: http://localhost:8086/actuator/health

## Database Connections

Connect to databases using any MySQL client:

**Auth DB:**
```
Host: localhost
Port: 3316
Database: auth_db
User: auth_user
Password: auth_pass
```

**Task DB:**
```
Host: localhost
Port: 3307
Database: task_db
User: task_user
Password: task_pass
```

**Query DB:**
```
Host: localhost
Port: 3308
Database: query_db
User: query_user
Password: query_pass
```

## RabbitMQ Configuration

### Exchange
- Name: `task.exchange`
- Type: `topic`

### Queues
- `task.queue`: General task events
- `notification.queue`: Events for email notifications
- `query.sync.queue`: Events for CQRS synchronization

### Routing Keys
- `task.created`: Task creation events
- `task.updated`: Task update events
- `task.deleted`: Task deletion events
- `task.assigned`: Task assignment events (triggers email)
- `comment.added`: Comment addition events
- `deadline.warning`: Deadline warning events (triggers email)

## Troubleshooting

**Services not starting:**
1. Check if ports are already in use
2. Verify `.env` file exists and is properly configured
3. Check Docker daemon is running
4. View logs: `docker compose logs <service-name>`

**Database connection errors:**
1. Wait for database health checks to pass
2. Check credentials in `.env` file
3. Ensure database volumes are not corrupted

**RabbitMQ connection errors:**
1. Check RabbitMQ is healthy: `docker compose ps rabbitmq`
2. Verify credentials match in all services
3. Check RabbitMQ management UI for connection status
