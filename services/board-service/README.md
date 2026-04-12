# Board Service

Board management service with OWNER/MEMBER authorization.

## Features

- Create board (authenticated user becomes OWNER)
- Delete board (OWNER only)
- Add member to board (OWNER only)
- Add member by `userId` or `username` (OWNER only)
- Remove member from board (OWNER only)
- View board and list my boards (OWNER and MEMBER)
- JWT Bearer authentication

## Endpoints

- `GET /health`
- `GET /actuator/health`
- `POST /api/boards`
- `GET /api/boards`
- `GET /api/boards/{boardId}`
- `DELETE /api/boards/{boardId}`
- `POST /api/boards/{boardId}/members`
- `DELETE /api/boards/{boardId}/members/{memberUserId}`

### Add Member Request

`POST /api/boards/{boardId}/members`

Use one of the following payloads:

```json
{
	"userId": 2,
	"role": "MEMBER"
}
```

or

```json
{
	"username": "alice",
	"role": "MEMBER"
}
```

## Run

```bash
mvn clean package
java -jar target/board-service-1.0.0.jar
```
