# Analysis and Design — Business Process Automation Solution

> **Goal**: Analyze a specific business process and design a service-oriented automation solution (SOA/Microservices).
> Scope: 4–6 week assignment — focus on **one business process**, not an entire system.

**References:**
1. *Service-Oriented Architecture: Analysis and Design for Services and Microservices* — Thomas Erl (2nd Edition)
2. *Microservices Patterns: With Examples in Java* — Chris Richardson
3. *Bài tập — Phát triển phần mềm hướng dịch vụ* — Hung Dang (available in Vietnamese)

---

## Part 1 — Problem Statement

### 1.1 Business Process Definition

**Domain**: Collaborative Productivity & Project Management

**Problem**: Facilitate team collaboration and task management for distributed teams by automating the creation, assignment, tracking, and communication of work items across team members working on shared boards.

**Business Process**: Kanban Board Task Management & Collaboration
- Users create boards to organize their projects
- Board owners invite team members to collaborate
- Team members create, assign, and update tasks on the board
- System tracks task lifecycle (To Do → In Progress → Done)
- Team members add comments and collaborate on tasks
- System notifies team members of task updates and comments

**Actors**:
- **User/Board Owner**: Creates boards, invites members, creates and assigns tasks
- **Team Member**: Participates in boards, creates tasks, updates task status, adds comments
- **System**: Authenticates users, manages boards and tasks, publishes events, sends notifications
- **External Gateway**: Payment integration (reserved for future expansion)

**Scope**:
- **In Scope:**
  - User authentication and JWT-based authorization
  - Board creation and management (OWNER/MEMBER roles)
  - Task CRUD operations and status workflow
  - Task comments and collaboration features
  - Event-driven architecture for real-time updates
  - Query service for optimized read operations (CQRS pattern)
  - Email notifications for task events

- **Out of Scope:**
  - Advanced project portfolio management (Gantt charts, resource planning)
  - AI-powered task suggestions or automation
  - Budget tracking and billing
  - Time tracking and reporting
  - File attachments and document management
  - Mobile app
  - Real-time WebSocket notifications

### 1.2 Existing Systems & Integrations

List existing systems, databases, or legacy logic related to this process.

| System/Component | Type | Current Role | Interaction Method |
|------------------|------|--------------|-------------------|
| MySQL Database (Auth DB) | Internal Database | Stores user authentication data, credentials, JWT tokens | Direct JDBC/JPA via Auth Service |
| MySQL Database (Task DB) | Internal Database | Stores board, task, and comment data | Direct JDBC/JPA via Board/Task Services |
| RabbitMQ Message Broker | Event Bus | Publishes and consumes domain events for CQRS pattern | AMQP protocol |
| Email Service (SMTP) | External Service | Sends email notifications for task events | RESTful API or SMTP protocol |
| API Gateway | Router | Routes HTTP requests to appropriate microservices | HTTP/REST |

### 1.3 Non-Functional Requirements

Non-functional requirements serve as input for identifying Utility Service and Microservice Candidates in step 2.7.

| Requirement    | Description |
|----------------|-------------|
| Performance    | Task operations (create, update, view) should complete in < 500ms. Query service should handle 100+ concurrent reads per second. |
| Security       | JWT-based authentication for all protected endpoints. Authorization checks (OWNER/MEMBER roles). Secure communication between services via Docker network isolation. |
| Scalability    | Horizontal scaling of Task and Board services. RabbitMQ event bus for async processing. Read model (Query Service) scales independently from write model. |
| Availability   | Target 99% uptime. Graceful degradation when dependent services fail. Event publishing to queue should not block API responses. |
| Maintainability | Clear separation of concerns (entity vs. task services). Event logging for audit trail. Monitoring and health checks for all services. |

---

## Part 2 — Service-Oriented Analysis

### 2.1 Business Process Decomposition

Analyze and decompose the business process from 1.1 into granular, atomic steps. Each step should represent a distinct business or technical action.

| Step | Activity | Actor | Description | Type |
|------|----------|-------|-------------|------|
| 1 | User Login | System | User provides credentials (username, password) | [AUTHENTICATE] |
| 2 | Validate Credentials | Auth Service | Verify user credentials against database, return JWT token | ✅ |
| 3 | Store/Cache JWT Token | Client | Client stores token locally for subsequent requests | [CLIENT_SIDE] |
| 4 | Create Board | User | Authenticated user initiates board creation with name | [USER_ACTION] |
| 5 | Validate Board Owner | Board Service | Confirm user is authenticated and has permission to create board | ✅ |
| 6 | Create Board Record | Board Service | Insert board record into database, set user as OWNER | ✅ |
| 7 | Retrieve Board Details | User | User requests to view board information | [USER_ACTION] |
| 8 | Validate Board Access | Board Service | Verify user is OWNER or MEMBER of the board | ✅ |
| 9 | Return Board Data | Board Service | Fetch and return board details with member list | ✅ |
| 10 | Invite Team Member | Board Owner | Owner selects user to add as MEMBER | [USER_ACTION] |
| 11 | Validate Member Addition | Board Service | Check if user exists, not already a member | ✅ |
| 12 | Add Member to Board | Board Service | Insert member record, send event | ✅ |
| 13 | Create Task | Team Member | OWNER/MEMBER creates task on board with title, description | [USER_ACTION] |
| 14 | Validate Task Creation | Task Service | Verify user is member of board, board exists | ✅ |
| 15 | Create Task Record | Task Service | Insert task into database, set creator as owner | ✅ |
| 16 | Publish Task Created Event | Task Service | Emit TASK_CREATED event to RabbitMQ | ✅ |
| 17 | Update Task Status | Team Member | OWNER/MEMBER changes task status (To Do → In Progress → Done) | [USER_ACTION] |
| 18 | Validate Status Transition | Task Service | Verify user is member of board, task exists | ✅ |
| 19 | Update Status Record | Task Service | Update task status in database | ✅ |
| 20 | Publish Task Updated Event | Task Service | Emit TASK_UPDATED event to RabbitMQ | ✅ |
| 21 | Add Comment to Task | Team Member | OWNER/MEMBER adds comment on task | [USER_ACTION] |
| 22 | Validate Comment Creation | Task Service | Verify user is member of board, task exists | ✅ |
| 23 | Create Comment Record | Task Service | Insert comment into database with timestamp | ✅ |
| 24 | Publish Comment Added Event | Task Service | Emit COMMENT_ADDED event to RabbitMQ | ✅ |
| 25 | Consume Task Events | Query Service | Subscribe to RabbitMQ task events | ✅ |
| 26 | Update Read Model | Query Service | Update denormalized task data in query database for fast reads | ✅ |
| 27 | Query Task List | User | User requests filtered/sorted task list | [USER_ACTION] |
| 28 | Retrieve from Read Model | Query Service | Fetch optimized task list from query database | ✅ |
| 29 | Return Task List | Query Service | Return paginated, filtered task results | ✅ |
| 30 | Delete Task | Board Owner | OWNER deletes task (MEMBER cannot delete) | [USER_ACTION] |
| 31 | Validate Deletion Permission | Task Service | Verify user is OWNER of task or board | ✅ |
| 32 | Delete Task Record | Task Service | Mark task as deleted or remove from database | ✅ |
| 33 | Publish Task Deleted Event | Task Service | Emit TASK_DELETED event to RabbitMQ | ✅ |

### 2.2 Unsuitable Actions

Actions marked as [UNSUITABLE] or [CLIENT_SIDE] or [USER_ACTION] are not suitable for backend service encapsulation:
- **[USER_ACTION]**: UI/presentation layer interactions, handled by frontend
- **[CLIENT_SIDE]**: Client-side logic, not backend business logic
- **[AUTHENTICATE]**: Handled by Auth Service, not repeated in other services

### 2.3 Entity Service Candidates

Identify business entities and group reusable (agnostic) actions into Entity Service Candidates.

| Entity | Service Candidate | Agnostic Actions | Justification |
|--------|-------------------|-----------------|---------------|
| User | **Auth Service** | Validate credentials, issue/validate JWT tokens, store user info | Reusable across all services for authentication & authorization |
| Board | **Board Service** | Create board, retrieve board details, add/remove members, validate board access | Board CRUD and member management are entity-specific (agnostic to tasks) |
| Task | **Task Service** | Create task, retrieve task details, update task, validate task access | Task CRUD operations are reusable by any process involving tasks |

**Entity Service Diagram:**
```plaintext
┌──────────────────┐
│  Auth Service    │  (Agnostic: User authentication)
└──────────────────┘
         ▲
         │ (Validate JWT)
         │
┌──────────────────────────────────────────────┐
│  Board Service                     │  Task Service       │
│  - Create/Delete Board             │  - Create/Update/Delete Task     │
│  - Add/Remove Members              │  - Update Task Status & Comments │
│  - Retrieve Board Details          │  - Retrieve Task Details         │
└──────────────────────────────────────────────┘
```

### 2.4 Task Service Candidate

Identify process-specific (non-agnostic) actions that orchestrate multiple entity services.

| Non-agnostic Action | Task Service Candidate | Justification |
|---------------------|----------------------|---------------|
| Orchestrate board and task operations workflow | **Enrollment Orchestration** (implicit in gateway) | Coordinates create board → add members → create tasks workflow, specific to this business process |
| Coordinate task assignment and notifications | **Task Management Workflow** | Manages task lifecycle state machine and publishes events for team notifications |

### 2.5 REST Resources Mapping

Map entities/processes to REST URI resources following RESTful conventions.

| Entity / Process | Resource URI | Description |
|------------------|--------------|-------------|
| User Authentication | `/auth/login` | User login endpoint |
| User Verification | `/auth/validate` | Verify JWT token validity |
| User Profile | `/users/{userId}` | Retrieve user information |
| Boards | `/api/boards` | Retrieve or create boards |
| Board Details | `/api/boards/{boardId}` | Get specific board, update, or delete |
| Board Members | `/api/boards/{boardId}/members` | Add or list members |
| Board Member Detail | `/api/boards/{boardId}/members/{memberId}` | Remove member |
| Tasks | `/api/tasks` | List or create tasks |
| Task Details | `/api/tasks/{taskId}` | Get, update, or delete specific task |
| Task Status | `/api/tasks/{taskId}/status` | Update task status (state machine) |
| Task Comments | `/api/tasks/{taskId}/comments` | Add or list comments on task |
| Query Tasks | `/api/query/tasks` | Query/filter tasks (read model) |

### 2.6 HTTP Methods for Resources

| Resource | GET | POST | PUT | DELETE | PATCH |
|----------|-----|------|-----|--------|-------|
| `/auth/login` | — | ✅ Authenticate | — | — | — |
| `/auth/validate` | — | ✅ Verify token | — | — | — |
| `/api/boards` | ✅ List boards | ✅ Create board | — | — | — |
| `/api/boards/{id}` | ✅ Get detail | — | ✅ Update | ✅ Delete | — |
| `/api/boards/{id}/members` | — | ✅ Add member | — | — | — |
| `/api/boards/{id}/members/{uid}` | — | — | — | ✅ Remove | — |
| `/api/tasks` | ✅ List tasks | ✅ Create task | — | — | — |
| `/api/tasks/{id}` | ✅ Get detail | — | ✅ Update | ✅ Delete | — |
| `/api/tasks/{id}/status` | — | — | — | — | ✅ Patch status |
| `/api/tasks/{id}/comments` | ✅ List comments | ✅ Add comment | — | — | — |
| `/api/query/tasks` | ✅ Query & filter | — | — | — | — |
| `/health` | ✅ Health check | — | — | — | — |

### 2.7 Utility Services & Microservice Candidates

Based on Non-Functional Requirements (1.3), identify cross-cutting or autonomous services.

| Candidate | Type | Justification | Non-Functional Impact |
|-----------|------|---------------|--------------------|
| **Auth Service** | Utility | JWT validation, user credential management - used by all services | Security: Authentication/Authorization across system |
| **Notification Service** | Utility | Email notifications for task events - decoupled technical concern | Scalability: Async processing, doesn't block task operations |
| **Query Service** | Microservice | Maintains denormalized read model from RabbitMQ events (CQRS pattern) | Performance: Read operations scale independently, 100+ ops/sec |
| **API Gateway** | Infrastructure | Routes requests, manages cross-cutting concerns (rate limits, logging) | Availability: Single entry point, request filtering |
| **Event Bus (RabbitMQ)** | Infrastructure | Asynchronous communication for domain events, decouples services | Scalability: Enables async processing, loose coupling |

### 2.8 Service Composition & Interaction

Sequence diagram showing how services collaborate to fulfill key business processes.

![SequenceDiagram](./asset/sequenceDiagram.png)

---

## Part 3 — Service-Oriented Design

### 3.1 Uniform Contracts (OpenAPI Specifications)

#### **Auth Service**

**Purpose**: Authentication and JWT token management

| Endpoint | Method | Description | Request | Response | Status Codes |
|----------|--------|-------------|---------|----------|--------------|
| `/health` | GET | Service health check | — | `{"status": "ok"}` | 200 |
| `/auth/login` | POST | User login with credentials | `{username, password}` | `{token, userId, email}` | 200, 400, 401 |
| `/auth/validate` | POST | Validate JWT token | `{token}` | `{userId, email, valid}` | 200, 401 |
| `/actuator/health` | GET | Spring Boot health actuator | — | Health details | 200 |

**Request/Response Examples:**

```json
// POST /auth/login
{
  "username": "john.doe",
  "password": "securePass123"
}

// Response 200
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": 1,
  "email": "john.doe@example.com"
}

// POST /auth/validate
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}

// Response 200
{
  "userId": 1,
  "email": "john.doe@example.com",
  "valid": true
}
```

---

#### **Board Service**

**Purpose**: Board creation, management, and member authorization

| Endpoint | Method | Description | Auth | Response | Status Codes |
|----------|--------|-------------|------|----------|--------------|
| `/health` | GET | Service health check | — | `{"status": "ok"}` | 200 |
| `/api/boards` | POST | Create new board | JWT | `{boardId, name, ownerId, createdAt}` | 201, 400, 401 |
| `/api/boards` | GET | Get user's boards (OWNER/MEMBER) | JWT | `[{boardId, name, ownerId, memberCount}]` | 200, 401 |
| `/api/boards/{boardId}` | GET | Get board details (OWNER/MEMBER) | JWT | Board object with members | 200, 401, 403, 404 |
| `/api/boards/{boardId}` | DELETE | Delete board (OWNER only) | JWT | `{success: true}` | 200, 401, 403, 404 |
| `/api/boards/{boardId}/members` | POST | Add member to board (OWNER) | JWT | `{memberId, userId, boardId, role}` | 201, 400, 401, 403 |
| `/api/boards/{boardId}/members/{memberId}` | DELETE | Remove member (OWNER) | JWT | `{success: true}` | 200, 401, 403, 404 |
| `/actuator/health` | GET | Spring Boot health | — | Health details | 200 |

**Request/Response Examples:**

```json
// POST /api/boards
{
  "name": "Q1 Product Launch"
}

// Response 201
{
  "boardId": 42,
  "name": "Q1 Product Launch",
  "ownerId": 1,
  "createdAt": "2026-04-12T10:00:00Z"
}

// POST /api/boards/42/members
{
  "userId": 2,
  "role": "MEMBER"
}

// Response 201
{
  "memberId": 101,
  "userId": 2,
  "boardId": 42,
  "role": "MEMBER"
}
```

---

#### **Task Service**

**Purpose**: Task CRUD, status workflow, comments, and event publishing

| Endpoint | Method | Description | Auth | Response | Status Codes |
|----------|--------|-------------|------|----------|--------------|
| `/health` | GET | Service health check | — | `{"status": "ok"}` | 200 |
| `/api/tasks` | POST | Create task on board | JWT | `{taskId, boardId, title, status, createdBy}` | 201, 400, 401, 403 |
| `/api/tasks` | GET | List tasks by boardId | JWT | `[{taskId, title, status, assignee}]` | 200, 401, 400 |
| `/api/tasks/{taskId}` | GET | Get task detail | JWT | Full task object | 200, 401, 403, 404 |
| `/api/tasks/{taskId}` | PUT | Update task (MEMBER) | JWT | Updated task | 200, 400, 401, 403, 404 |
| `/api/tasks/{taskId}` | DELETE | Delete task (OWNER only) | JWT | `{success: true}` | 200, 401, 403, 404 |
| `/api/tasks/{taskId}/status` | PATCH | Update task status | JWT | Updated task | 200, 400, 401, 403, 404 |
| `/api/tasks/{taskId}/comments` | POST | Add comment to task | JWT | `{commentId, taskId, text, author}` | 201, 400, 401, 403 |
| `/api/tasks/{taskId}/comments` | GET | List task comments | JWT | `[{commentId, text, author, createdAt}]` | 200, 401, 403 |
| `/actuator/health` | GET | Spring health | — | Health details | 200 |

**Request/Response Examples:**

```json
// POST /api/tasks
{
  "boardId": 42,
  "title": "Implement user dashboard",
  "description": "Create responsive dashboard UI",
  "assigneeId": 3
}

// Response 201
{
  "taskId": 1001,
  "boardId": 42,
  "title": "Implement user dashboard",
  "status": "TODO",
  "createdBy": 1,
  "createdAt": "2026-04-12T10:15:00Z"
}

// PATCH /api/tasks/1001/status
{
  "status": "IN_PROGRESS"
}

// Post /api/tasks/1001/comments
{
  "text": "Started working on this task"
}

// Response 201
{
  "commentId": 5001,
  "taskId": 1001,
  "text": "Started working on this task",
  "author": 3,
  "createdAt": "2026-04-12T10:20:00Z"
}
```

---

#### **Query Service**

**Purpose**: Read-side CQRS queries with optimized denormalized data

| Endpoint | Method | Description | Auth | Response | Status Codes |
|----------|--------|-------------|------|----------|--------------|
| `/health` | GET | Service health check | — | `{"status": "ok"}` | 200 |
| `/api/query/tasks` | GET | Query/filter tasks (read model) | JWT | `[{taskId, title, status, board, assignee}]` | 200, 400, 401 |
| `/api/query/tasks/{taskId}` | GET | Get task from read model | JWT | Denormalized task | 200, 401, 404 |
| `/actuator/health` | GET | Spring Boot health | — | Health details | 200 |

**Query Parameters for `/api/query/tasks`:**
- `boardId` (required): Filter tasks by board
- `status` (optional): Filter by status (TODO, IN_PROGRESS, DONE)
- `assigneeId` (optional): Filter by assignee
- `search` (optional): Search by title/description
- `page` (optional): Pagination page number
- `limit` (optional): Results per page

**Request/Response Example:**

```json
// GET /api/query/tasks?boardId=42&status=IN_PROGRESS&page=1&limit=10
// Response 200
{
  "tasks": [
    {
      "taskId": 1001,
      "title": "Implement user dashboard",
      "status": "IN_PROGRESS",
      "boardId": 42,
      "createdAt": "2026-04-12T10:15:00Z",
      "assignee": {
        "userId": 3,
        "name": "Alice Developer",
        "email": "alice@example.com"
      },
      "comments": 5,
      "updateAt": "2026-04-12T10:30:00Z"
    }
  ],
  "pagination": {
    "page": 1,
    "limit": 10,
    "total": 23
  }
}
```

---

### 3.2 Service Logic Design

Service internal processing flows using PlantUML activity diagrams.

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

### 3.3 Event Publish/Subscribe Model

Events published to RabbitMQ for asynchronous processing:

| Event | Publisher | Consumer | Payload |
|-------|-----------|----------|---------|
| `TASK_CREATED` | Task Service | Query Service, Notification Service | `{taskId, boardId, title, createdBy, createdAt}` |
| `TASK_UPDATED` | Task Service | Query Service, Notification Service | `{taskId, boardId, title, description, updatedAt}` |
| `TASK_DELETED` | Task Service | Query Service, Notification Service | `{taskId, boardId, deletedAt}` |
| `TASK_ASSIGNED` | Task Service | Notification Service | `{taskId, assigneeId, assigneeName, assigneeEmail}` |
| `COMMENT_ADDED` | Task Service | Query Service, Notification Service | `{taskId, commentId, authorId, text, createdAt}` |

---

### 3.4 Authorization Model

Role-based access control (RBAC) for board and task operations:

| Resource | Owner | Member | Non-member | Admin |
|----------|-------|--------|------------|-------|
| View board | ✅ | ✅ | ❌ | ✅ |
| Create board | ✅ | — | — | ✅ |
| Delete board | ✅ | — | — | ✅ |
| Add/remove members | ✅ | — | — | ✅ |
| Create task | ✅ | ✅ | ❌ | ✅ |
| Update task | ✅ | ✅ | ❌ | ✅ |
| Delete task | ✅ | — | — | ✅ |
| Update task status | ✅ | ✅ | ❌ | ✅ |
| Add comment | ✅ | ✅ | ❌ | ✅ |
| Query tasks | ✅ | ✅ | ❌ | ✅ |

---

### 3.5 Data Flow Diagrams

#### Complete Task Creation Flow

![Complete Task Creation Flow](./asset/completeTask.png)

---

## Summary

This analysis presents a **Kanban Board Management System** using:

- **Architecture Pattern**: Microservices with Event-Driven (CQRS)
- **Communication**:
  - Synchronous: HTTP/REST between services via API Gateway
  - Asynchronous: RabbitMQ pub/sub for domain events
- **Data Isolation**: Database per service (Auth DB, Task DB)
- **Scalability**: Query Service scales independently via event-driven read model
- **Security**: JWT authentication with role-based authorization (OWNER/MEMBER)
- **Resilience**: Event queue ensures eventual consistency; service failures don't lose data
