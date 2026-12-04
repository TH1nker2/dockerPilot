# DockerPilot

**版本：** v0.1.0

DockerPilot 是一款单容器部署的 Docker 可视化管理平台，运行在 Linux 内网离线环境，通过挂载宿主机 Docker Socket 管理宿主机 Docker Engine。

当前 `v0.1.0` 是整合后的统一版本基线，包含容器、镜像、Compose、网络、数据卷、
监控、任务、审计、系统配置、备份恢复、终端、中英文和双主题等全部现有能力。

## 功能

- 登录认证：JWT 会话、BCrypt 密码、登录失败锁定、修改密码
- 工作台：Docker 连接状态、容器/镜像/网络/卷统计、宿主资源、异常退出容器、快捷入口
- 容器管理：列表、创建、高级资源配置、详情、启停/重启/暂停/恢复、重命名、删除、克隆重建、SSE 流式日志、日志下载和 Web 终端
- 镜像管理：列表、详情、拉取、Tag、推送、删除、离线导入/导出、Dockerfile 构建和关联容器
- Compose V2：项目创建、文件与目录导入、外部项目识别、Monaco YAML 编辑、config 校验、部署/停止/重启/Down、版本历史与 Diff/恢复、项目日志与容器
- 网络管理：列表、详情、创建、删除、连接容器和断开连接
- 数据卷管理：列表、详情、创建、关联容器和删除
- 资源监控：主机与容器实时指标、近 24 小时历史、采样间隔与保留策略
- 异步任务：任务状态机、SSE 事件、取消、重启恢复、过期文件清理
- 日志与审计：关键操作审计、系统日志查询、筛选和下载
- 系统管理：系统信息、运行配置、健康检查、数据库与 Compose 文件备份恢复
- 自身容器与自身 Compose 项目保护
- Light / Dark 主题（顶栏切换、跟随系统首次默认、localStorage 记忆）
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
java -jar target/docker-pilot-backend-0.1.0.jar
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
- [国际化需求](docs/i18n-requirements.md)
- [版本记录](CHANGELOG.md)
