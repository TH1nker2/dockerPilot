# DockerPilot

**版本：** v0.3.0

DockerPilot 是一款单容器部署的 Docker 可视化管理平台，运行在 Linux 内网离线环境，通过挂载宿主机 Docker Socket 管理宿主机 Docker Engine。

## 已实现功能

- 登录认证：JWT 会话、BCrypt 密码、登录失败锁定、修改密码
- 工作台：Docker 连接状态、容器/镜像/网络/卷统计、宿主资源、异常退出容器、快捷入口
- 容器管理：列表、创建、详情、启停/重启/暂停/恢复/强制停止/删除/重命名、SSE 流式日志
- 镜像管理：列表、详情、拉取、Tag、推送、删除、离线导入/导出、关联容器
- Compose V2：项目创建、Monaco YAML 编辑、config 校验、部署/停止/重启/Down、版本历史与 Diff/恢复、项目日志与容器
- 异步任务：任务状态机、SSE 事件、取消、重启恢复、过期文件清理
- 操作审计：容器/镜像/Compose 关键操作落库，前端操作日志页
- 自身容器与自身 Compose 项目保护
- Light / Dark 主题（顶栏切换、跟随系统首次默认、localStorage 记忆）

## v0.2.0 / v0.3.0 新增

- 网络与数据卷管理
- 主机/容器资源监控、SQLite 历史与 ECharts 图表
- 系统健康检查、配置管理、数据库备份与恢复
- 容器高级配置（DNS/CPU/内存）与克隆/重建
- Dockerfile 镜像构建（离线不拉取基础镜像）
- Web 容器终端（WebSocket + xterm.js）
- Compose 目录导入与外部项目识别
- 中英文国际化（i18n）与错误码本地化

## 技术栈

- 后端：JDK 21、Spring Boot 3.3、Spring Security、docker-java、MyBatis-Plus、SQLite、JWT
- 前端：Vue 3、TypeScript、Vite、Element Plus、Pinia、Vue Router、Monaco Editor

## 本地开发

后端：

```bash
cd backend
mvn spring-boot:run
```

Windows + Docker Desktop 本地联调：

```powershell
$env:DOCKER_HOST='npipe:////./pipe/docker_engine'
java -jar target/docker-pilot-backend-0.3.0.jar
```

前端：

```bash
cd frontend
npm install
npm run dev
```

访问 `http://localhost:5173`。默认管理员账号为 `admin`，默认密码为 `admin123`；可通过 `ADMIN_PASSWORD` 覆盖，首次登录后请立即修改。

## 离线部署

见 [deploy/README.md](deploy/README.md)。

## 文档

- [架构设计](docs/architecture-design.md)
- [API 接口](docs/api.md)
- [数据库设计](docs/database.md)
- [部署说明](docs/deployment.md)
- [主题需求](docs/theme-selection-requirements.md)
