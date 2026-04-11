# Query Service

Read-side service for CQRS.

## Features

- Consume RabbitMQ task events and maintain read model in query-db
- Query task list with filters and search keyword
- Query task detail by id
- JWT Bearer authentication

## Endpoints

- GET /health
- GET /actuator/health
- GET /api/query/tasks
- GET /api/query/tasks/{taskId}
