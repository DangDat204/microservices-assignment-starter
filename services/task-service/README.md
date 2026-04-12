# Task Service

Task command-side service for CRUD task, status workflow, comment, and event publishing.

## Features

- Create task (MEMBER/OWNER)
- List tasks by board and view task detail (MEMBER/OWNER)
- Update task and update status (MEMBER/OWNER)
- Assign one or multiple tasks to a board member (OWNER only)
- Delete task (OWNER only)
- Add/list comments on task (MEMBER/OWNER)
- Publish RabbitMQ events: `TASK_CREATED`, `TASK_UPDATED`, `TASK_DELETED`, `TASK_ASSIGNED`, `COMMENT_ADDED`
- Enrich `TASK_ASSIGNED` event with `assigneeEmail` and `assigneeName` from Auth Service
- JWT Bearer authentication

## Endpoints

- `GET /health`
- `GET /actuator/health`
- `POST /api/tasks`
- `GET /api/tasks?boardId={boardId}`
- `GET /api/tasks/{taskId}`
- `PUT /api/tasks/{taskId}`
- `PATCH /api/tasks/{taskId}/status`
- `PATCH /api/tasks/assignments`
- `DELETE /api/tasks/{taskId}`
- `POST /api/tasks/{taskId}/comments`
- `GET /api/tasks/{taskId}/comments`

## Run

```bash
mvn clean package
java -jar target/task-service-1.0.0.jar
```
