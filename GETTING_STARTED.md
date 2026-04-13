# Getting Started — Kanban Board Microservices Project

> This file explains **how to set up and work with this project**. Read this first!

---

## Prerequisites

- [Docker Desktop](https://docs.docker.com/get-docker/) (includes Docker Compose)
- [Git](https://git-scm.com/)
- An AI coding tool (recommended): [GitHub Copilot](https://github.com/features/copilot), [Cursor](https://cursor.sh), or [Claude Code](https://docs.anthropic.com/en/docs/claude-code)

---

## Quick Start

```bash
# 1. Clone the repository
git clone https://github.com/<your-username>/microservices-assignment-starter.git
cd microservices-assignment-starter

# 2. Initialize the project
cp .env.example .env

# 3. Build and run all services
docker compose up --build

# Wait 30-40 seconds for all services to start and databases to initialize

# 4. Verify services are running
curl http://localhost:8080/health       # Gateway
curl http://localhost:8081/health       # Auth Service
curl http://localhost:8082/health       # Board Service
curl http://localhost:8083/health       # Task Service
curl http://localhost:8084/health       # Query Service
curl http://localhost:8085/health       # Notification Service
curl http://localhost:3000              # Frontend
```

### Using Make (optional)

```bash
make help      # Show all available commands
make init      # Initialize project
make up        # Build and start all services
make down      # Stop all services
make logs      # View logs
make clean     # Remove everything
```

---

## Project Structure

```
microservices-assignment-starter/
├── README.md                       # Project overview (YOUR deliverable)
├── GETTING_STARTED.md              # This file — setup guide
├── .env.example                    # Environment variable template
├── docker-compose.yml              # Multi-container orchestration
├── Makefile                        # Common development commands
│
├── docs/                           # Documentation (YOUR deliverable)
│   ├── analysis-and-design.md      # SOA/Erl analysis & service design
│   ├── architecture.md             # Architecture patterns & deployment
│   ├── asset/                      # Images, diagrams, visual assets
│   └── api-specs/                  # OpenAPI 3.0 specifications
│       ├── auth-service.yaml
│       ├── board-service.yaml
│       ├── task-service.yaml
│       ├── query-service.yaml
│       └── notification-service.yaml
│
├── frontend/                       # React frontend application
│   ├── Dockerfile
│   ├── readme.md
│   └── src/
│       ├── app.js
│       ├── index.html
│       └── styles.css
│
├── gateway/                        # Node.js API Gateway
│   ├── Dockerfile
│   ├── readme.md
│   ├── package.json
│   └── src/
│       └── server.js
│
├── services/                       # Backend microservices
│   ├── auth-service/               # User authentication & JWT
│   │   ├── Dockerfile
│   │   ├── pom.xml
│   │   ├── README.md
│   │   └── src/main/java/com/taskboard/auth/
│   │
│   ├── board-service/              # Board CRUD & member management
│   │   ├── Dockerfile
│   │   ├── pom.xml
│   │   ├── README.md
│   │   └── src/main/java/com/taskboard/board/
│   │
│   ├── task-service/               # Task CRUD & event publishing
│   │   ├── Dockerfile
│   │   ├── pom.xml
│   │   ├── README.md
│   │   └── src/main/java/com/taskboard/task/
│   │
│   ├── query-service/              # Read-model queries (CQRS)
│   │   ├── Dockerfile
│   │   ├── pom.xml
│   │   ├── README.md
│   │   └── src/main/java/com/taskboard/query/
│   │
│   ├── notification-service/       # Email notifications (event consumer)
│   │   ├── Dockerfile
│   │   ├── pom.xml
│   │   ├── README.md
│   │   └── src/main/java/com/taskboard/notification/
│   │
│   └── shared-lib/                 # Spring Boot shared library
│       ├── pom.xml
│       └── src/main/java/com/taskboard/shared/
│
├── scripts/                        # Utility scripts
│   ├── init.sh
│   └── test-*.ps1                 # PowerShell test scripts
│
└── .ai/                            # AI-assisted development
    └── AGENTS.md                   # Agent instructions (source of truth)
```

---

## Recommended Workflow

### Phase 1: Analysis & Design ✅
- [x] Read and understand the starter template
- [x] Completed [`docs/analysis-and-design.md`](docs/analysis-and-design.md)
  - Business process decomposition (33 steps)
  - Service-oriented analysis & design
  - REST resources mapping
  - Event publish/subscribe model
  - Authorization model (RBAC)

### Phase 2: Architecture & API Design ✅
- [x] Service selection and patterns in [`docs/architecture.md`](docs/architecture.md)
  - CQRS pattern (Task Service = write, Query Service = read)
  - Event-driven architecture (RabbitMQ)
  - Database per service (Auth DB, Task DB, Query DB)
  - Inter-service communication matrix
- [x] OpenAPI specs in [`docs/api-specs/`](docs/api-specs/) ✅
  - `auth-service.yaml` — Register, Login, Validate, User Profile
  - `board-service.yaml` — Board CRUD, Member Management
  - `task-service.yaml` — Task CRUD, Assignments, Comments
  - `query-service.yaml` — Advanced task queries with filters
  - `notification-service.yaml` — Event consumer schemas

### Phase 3: Implementation
- [ ] Set up development environment
  ```bash
  docker compose up --build
  ```

- [ ] Verify all services start and health checks pass
  ```bash
  curl http://localhost:8080/health
  curl http://localhost:8081/health
  # ... etc for all services
  ```

- [ ] Test sample API calls (see below)

- [ ] Implement business logic if adding features

### Phase 4: Documentation & Finalization
- [ ] Verify `docker compose up --build` works end-to-end
- [ ] Update team members in [`README.md`](README.md)
- [ ] Update each service's `readme.md`
- [ ] Commit and push to GitHub
- [ ] Submit assignment link


## Service Details

| Service | Port | Purpose | Tech Stack |
|---------|------|---------|-----------|
| **Frontend** | 3000 | React UI | React.js, Axios |
| **Gateway** | 8080 | HTTP routing, auth | Node.js, Express |
| **Auth Service** | 8081 | JWT, user mgmt | Java, Spring Boot |
| **Board Service** | 8082 | Board CRUD | Java, Spring Boot |
| **Task Service** | 8083 | Task CRUD, events | Java, Spring Boot |
| **Query Service** | 8084 | Read-model queries | Java, Spring Boot |
| **Notification Service** | 8085 | Email notifications | Java, Spring Boot |
| **RabbitMQ** | 5672 | Message broker | RabbitMQ |
| **RabbitMQ UI** | 15672 | Admin panel | (user: guest, pass: guest) |

---

## Development

### Individual Service Setup (Local)

```bash
# Auth Service
cd services/auth-service
mvn clean package
java -jar target/auth-service-1.0.0.jar

# Gateway
cd gateway
npm install
node src/server.js

# Task Service (watch mode with hot reload)
cd services/task-service
mvn spring-boot:run
```

### View Logs

```bash
# All services combined
docker compose logs -f

# Follow logs for specific service
docker compose logs -f task-service
docker compose logs -f notification-service

# Last 50 lines
docker compose logs --tail 50
```

### Stop Services

```bash
# Stop all containers
docker compose down

# Stop and remove volumes (clean slate)
docker compose down -v
```

### Restart a Single Service

```bash
docker compose restart task-service
```

---

## Submission Checklist

> Use this checklist before submitting your assignment.

- [ ] All team members added to [`README.md`](README.md)
- [ ] `docker compose up --build` starts all services without errors
- [ ] All services respond to `GET /health` with `{"status": "ok"}`
- [ ] [`docs/analysis-and-design.md`](docs/analysis-and-design.md) is complete
- [ ] [`docs/architecture.md`](docs/architecture.md) is complete
- [ ] OpenAPI specs in `docs/api-specs/` match actual implementation
- [ ] Each service has a complete `readme.md` explaining:
  - Features implemented
  - Endpoints available
  - How to run locally
- [ ] Sample API calls work end-to-end (register → login → create board → create task → query)
- [ ] Git history shows team collaboration (multiple commits from different members)
- [ ] Code follows project conventions (indentation, naming, comments)

---

## Troubleshooting

### Services not starting

```bash
# Check if ports are already in use
# Kill and restart
docker compose down
docker compose up --build

# Check service logs
docker compose logs task-service
```

### Database connection errors

```bash
# Wait longer for database to initialize
sleep 30
docker compose logs auth-db
```

### Token validation failing

```bash
# Make sure token is passed in Authorization header
# Format: Bearer <token>
curl -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..." \
  http://localhost:8080/api/boards
```

### RabbitMQ not processing events

```bash
# Check RabbitMQ logs
docker compose logs rabbitmq

# View RabbitMQ management UI
open http://localhost:15672
# Default credentials: guest / guest
```

---

## Git Workflow

```
main (protected branch)
 ├── feature/auth-endpoints      ← member 1 works on auth
 ├── feature/task-crud           ← member 2 works on tasks
 ├── feature/query-service       ← member 3 works on queries
 └── feature/frontend-ui         ← member 4 works on UI
```

**Workflow:**
1. Create branch for your feature: `git checkout -b feature/<description>`
2. Make commits with meaningful messages
3. Push to GitHub: `git push origin feature/<description>`
4. Open Pull Request to `main` for team review
5. After approval, merge to `main`

**Example commits:**
```bash
git add .
git commit -m "feat(auth): add JWT token validation endpoint"
git commit -m "fix(task-service): handle null deadline gracefully"
git commit -m "docs(architecture): update inter-service communication matrix"
```

---

## Project Documentation

- 📋 **Analysis & Design**: [`docs/analysis-and-design.md`](docs/analysis-and-design.md)
  - Business process with 33-step decomposition
  - Service candidates and entity mapping
  - REST resource mapping
  - Uniform contracts (OpenAPI specs)
  - Authorization model

- 🏗️ **Architecture**: [`docs/architecture.md`](docs/architecture.md)
  - Pattern selection (CQRS, Event-Driven, Database per Service)
  - System components & tech stack
  - Inter-service communication matrix
  - Event flow diagrams
  - Deployment architecture

- 📍 **README**: [`README.md`](README.md)
  - Project overview
  - Architecture diagram
  - Getting started (quick setup)
  - API documentation links

---
 logs: `docker compose logs -f <service-name>`

---

**Good luck! 🚀**

Created for Microservices University Assignment — Kanban Board Task Management System
