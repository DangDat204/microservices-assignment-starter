# RabbitMQ Wiring Status

## Ket luan ngan gon

- RabbitMQ infra: da co (docker-compose)
- Task Service: da publish event
- Query Service: da consume va cap nhat read model
- Notification Service: da consume `TASK_ASSIGNED`/`DEADLINE_WARNING`

## Event flow hien tai

1. Task Service publish vao `task.exchange`
2. Routing keys:
- `task.created`
- `task.updated`
- `task.deleted`
- `task.assigned`
- `comment.added`
- `deadline.warning`

3. Queue bindings:
- `query.sync.queue` nhan: created/updated/deleted/assigned/comment.added
- `notification.queue` nhan: task.assigned/deadline.warning

## Trang thai runtime da verify

- Query Service consume event OK (co read-model data trong /api/query/tasks)
- Notification Service consume event OK (log da hien `Notification event received: TASK_ASSIGNED`)

## Gap con lai

- Email that su chua gui duoc vi payload task event hien tai chua co `assigneeEmail`
- Can enrich event (hoac Notification Service lookup email theo assigneeId)

## De xong hanh muc Notification email

Option A (de nhat):
- Task Service publish them `assigneeEmail` trong `TaskEventPublisher`

Option B:
- Notification Service goi sang Auth Service de lay email tu `assigneeId`

## File lien quan

- Producer:
  - services/task-service/src/main/java/com/taskboard/task/service/TaskEventPublisher.java
- Query consumer:
  - services/query-service/src/main/java/com/taskboard/query/service/TaskEventConsumer.java
- Notification consumer:
  - services/notification-service/src/main/java/com/taskboard/notification/service/NotificationEventConsumer.java
- Rabbit constants:
  - services/shared-lib/src/main/java/com/taskboard/shared/util/RabbitMQConstants.java
