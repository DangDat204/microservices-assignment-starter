# Frontend

## Overview

This is the frontend module of the microservices system. It provides the user interface and communicates with backend services through the API Gateway.

## Tech Stack

| Component        | Choice               |
|------------------|----------------------|
| Framework        | Plain HTML/CSS/JavaScript |
| Styling          | Custom CSS |
| Package Manager  | None |
| Build Tool       | None (static files) |

## Getting Started

```bash
# From project root
docker compose up frontend --build

# Open in browser
# http://localhost:3000
```

## Project Structure

```
frontend/
├── Dockerfile
├── readme.md
└── src/
	├── index.html
	├── styles.css
	└── app/
		├── main.js                 # Entry point
		├── api/                    # API clients
		├── core/                   # DOM + logger
		├── features/               # Auth, boards, tasks
		└── state/                  # App state store
```

## Environment Variables

| Variable       | Description                | Default                  |
|----------------|----------------------------|--------------------------|
| `API_BASE_URL` | URL of the API Gateway     | `http://localhost:8080`  |

## Build for Production

```bash
# Example:
# npm run build
# yarn build
```

## Notes

- All API calls should go through the **API Gateway** (`gateway`), not directly to individual services.
- Configure proxy or API base URL to point to the gateway.
- Demo features included:
	- Login
	- Board list and board selection
	- Invite member to selected board by username
	- Task list/search via Query Service
	- Update task status (TODO -> IN_PROGRESS -> DONE)
	- Priority/status visual badges and activity log