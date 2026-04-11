# Shared Library

Common utilities, DTOs, and event models shared across all microservices.

## Contents

### 📦 Utilities
- **JwtUtil**: JWT token generation, validation, and claims extraction
- **RabbitMQConstants**: RabbitMQ exchange, queue, and routing key constants

### 🎯 Enums
- **TaskStatus**: TODO, IN_PROGRESS, DONE
- **TaskPriority**: LOW, MEDIUM, HIGH
- **BoardRole**: OWNER, MEMBER
- **EventType**: TASK_CREATED, TASK_UPDATED, TASK_DELETED, TASK_ASSIGNED, COMMENT_ADDED, DEADLINE_WARNING

### 📨 Events
- **TaskEvent**: Event model for RabbitMQ messaging

### 📋 DTOs
- **UserDto**: User data transfer object
- **ApiResponse<T>**: Generic API response wrapper
- **ErrorResponse**: Error response model

## Usage

### Add as Dependency

In other service's `pom.xml`:

```xml
<dependency>
    <groupId>com.taskboard</groupId>
    <artifactId>shared-lib</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Install to Local Maven Repository

```bash
cd services/shared-lib
mvn clean install
```

### JWT Example

```java
@Autowired
private JwtUtil jwtUtil;

// Generate token
String token = jwtUtil.generateToken(username, userId, email);

// Validate token
boolean isValid = jwtUtil.validateToken(token);

// Extract claims
String username = jwtUtil.extractUsername(token);
Long userId = jwtUtil.extractUserId(token);
String email = jwtUtil.extractEmail(token);
```

### Event Publishing Example

```java
TaskEvent event = TaskEvent.builder()
    .eventType(EventType.TASK_ASSIGNED)
    .taskId(task.getId())
    .taskTitle(task.getTitle())
    .assigneeEmail(assignee.getEmail())
    .timestamp(LocalDateTime.now())
    .build();

rabbitTemplate.convertAndSend(
    RabbitMQConstants.TASK_EXCHANGE,
    RabbitMQConstants.TASK_ASSIGNED_KEY,
    event
);
```

### API Response Example

```java
// Success response
return ResponseEntity.ok(ApiResponse.success("Task created", taskDto));

// Error response
return ResponseEntity.badRequest().body(ApiResponse.error("Invalid input"));
```

## Build

```bash
mvn clean package
```

## Dependencies

- Spring Boot 3.2.5
- Java 17
- JJWT 0.12.5
- Lombok
- Jackson
