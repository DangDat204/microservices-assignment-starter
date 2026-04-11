# Notification Service

RabbitMQ consumer service for notification events.

## Features

- Consume `TASK_ASSIGNED` and `DEADLINE_WARNING` events
- Log notification payload for demo
- Send email when SMTP is configured and event has recipient email

## Endpoints

- GET /health
- GET /actuator/health
