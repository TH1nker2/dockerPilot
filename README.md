# DockerPilot

**Version:** v0.1.0

[English](README.md) | [简体中文](README.zh-CN.md)

DockerPilot is a self-hosted Docker management platform designed for intranet and
offline Linux environments. It runs as a single container and manages the host
Docker Engine through the Docker Socket.

## Features

- Authentication: JWT sessions, BCrypt passwords, login failure lockout, and password changes
- Dashboard: Docker connection state, resource statistics, host usage, abnormal exits, and quick links
- Containers: list, create, advanced resource configuration, inspect, start/stop/restart/pause/resume, rename, delete, clone/recreate, SSE logs, log download, and web terminal
- Images: list, inspect, pull, tag, push, delete, offline import/export, Dockerfile build, and related containers
- Compose V2: create projects, import files/directories, detect external projects, edit YAML with Monaco, validate config, up/stop/restart/down, version history with diff/restore, project logs, and containers
- Networks: list, inspect, create, delete, connect containers, and disconnect containers
- Volumes: list, inspect, create, view related containers, and delete
- Monitoring: host and container metrics, 24-hour history, sampling interval, and retention policy
- Async tasks: task state machine, SSE events, cancellation, restart recovery, and expired-file cleanup
- Logging and audit: operation audit trails, system log search, filtering, and download
- System management: system information, runtime configuration, health checks, database and Compose file backup/restore
- Protection for DockerPilot's own container and Compose project
- Light/dark themes with system preference on first visit and localStorage persistence
- Simplified Chinese/English interface and localized error codes
- Docker Buildx support for building Linux ARM64 images from an AMD64 host

## Tech Stack

- Backend: JDK 21, Spring Boot 3.3, Spring Security, docker-java, MyBatis-Plus, SQLite, JWT
- Frontend: Vue 3, TypeScript, Vite, Element Plus, Pinia, Vue Router, Monaco Editor

## Local Development

Start the backend:

```bash
cd backend
mvn spring-boot:run
```

Windows with Docker Desktop:

```powershell
# Use the Docker endpoint shown by: docker context inspect
$env:DOCKER_HOST='npipe:////./pipe/dockerDesktopLinuxEngine'
java -jar target/docker-pilot-backend-0.1.0.jar
```

Start the frontend:

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`. The default administrator account is `admin` with
password `admin123`. Set `ADMIN_PASSWORD` to override it, and change the password
immediately after the first login.

## Offline Deployment

See [deploy/README.md](deploy/README.md).

## Release Artifacts

Pushing a semantic-version tag such as `v0.1.0` creates a GitHub Release with
Linux amd64 and arm64 offline packages. Each architecture is published in both
ZIP and 7z formats and contains the Docker image archive, Compose file,
configuration, checksums, README, and Linux management scripts. Dockerfiles are
not included in the release packages.

## Documentation

- [Architecture](docs/architecture-design.md)
- [API](docs/api.md)
- [Database](docs/database.md)
- [Deployment](docs/deployment.md)
- [Theme requirements](docs/theme-selection-requirements.md)
- [Internationalization requirements](docs/i18n-requirements.md)
- [UI design system](docs/UI_DESIGN_SYSTEM.md)
- [User-facing copy guidelines](docs/COPY_GUIDELINES.md)
- [Changelog](CHANGELOG.md)

## License

This project is licensed under the [MIT License](LICENSE).
