# DockerPilot

**Latest release:** [v0.2.1](https://github.com/TH1nker2/dockerPilot/releases/tag/v0.2.1)

[English](README.md) | [简体中文](README.zh-CN.md)

DockerPilot is a self-hosted Docker management platform designed for intranet and
offline Linux environments. It runs as a single container and manages the host
Docker Engine through the Docker Socket.

## Features

- Authentication: JWT sessions, BCrypt passwords, login failure lockout, and password changes
- Dashboard: Docker connection state, resource statistics, host usage, abnormal exits, and quick links
- Containers: list, create, advanced resource configuration, inspect, start/stop/restart/pause/resume, rename, delete, clone/recreate, SSE logs, log download, and web terminal
- Images: list, inspect, pull, tag, push, delete, offline import and multi-image export across pages, Dockerfile builds, and related container counts
- Compose V2: create projects, import files/directories, detect external projects, edit YAML with Monaco, validate config, up/stop/restart/down, version history with diff/restore, project logs, and containers
- Networks: list, inspect, create, delete, connect containers, and disconnect containers
- Volumes: list, inspect, create, view related containers, and delete
- Monitoring: host and container metrics, rolling 30-minute charts, configurable sampling intervals, and history retention
- Async tasks: task state machine, SSE events, cancellation, restart recovery, and expired-file cleanup
- Logging and audit: operation audit trails, system log search, filtering, and download
- System management: system information, runtime configuration, health checks, database and Compose file backup/restore
- Docker Hub mirrors: view active mirror URLs, prepare configuration for the target Docker Engine, and verify changes after applying them on the host
- Self-protection: blocks operations in DockerPilot that could stop its own container or Compose project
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
# From backend/, set the endpoint shown by docker context inspect.
mvn package
$env:DOCKER_HOST='npipe:////./pipe/dockerDesktopLinuxEngine'
java -jar target/docker-pilot-backend-0.2.1.jar
```

Start the frontend:

```bash
cd frontend
npm ci
npm run dev
```

Open `http://localhost:5173`. The default administrator account is `admin` with
password `admin123`. Set `ADMIN_PASSWORD` to override it, and change the password
immediately after the first login.

## Offline Deployment

Download the Linux package for your target host from [v0.2.1](https://github.com/TH1nker2/dockerPilot/releases/tag/v0.2.1).
Choose amd64 or arm64, verify the archive against `SHA256SUMS.txt`, and extract it.
On a Linux host with Docker Engine and Compose V2, run `bash scripts/install.sh`
from the extracted directory, then open `http://<host-ip>:8080`.

See [the offline deployment guide](deploy/README.md) for storage permissions, backup, and service management.

## Release Artifacts

GitHub Actions checks that a pushed release tag matches the project and deployment versions, then publishes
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
