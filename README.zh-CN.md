# DockerPilot

**最新版本** [v0.2.1](https://github.com/TH1nker2/dockerPilot/releases/tag/v0.2.1)

[English](README.md) | [简体中文](README.zh-CN.md)

DockerPilot 是一款面向内网和离线 Linux 环境的自托管 Docker 可视化管理平台。
它以单容器方式运行，通过挂载宿主机 Docker Socket 管理宿主机 Docker Engine。

## 功能

- 登录认证：JWT 会话、BCrypt 密码、登录失败锁定和修改密码
- 工作台：Docker 连接状态、资源统计、宿主资源、异常退出容器和快捷入口
- 容器管理：列表、创建、高级资源配置、详情、启停/重启/暂停/恢复、重命名、删除、克隆重建、SSE 流式日志、日志下载和 Web 终端
- 镜像管理：列表、详情、拉取、Tag、推送、删除、离线导入、跨页勾选多个镜像导出、Dockerfile 构建和关联容器计数
- Compose V2：项目创建、文件与目录导入、外部项目识别、Monaco YAML 编辑、配置校验、部署/停止/重启/Down、版本历史与 Diff/恢复、项目日志和容器
- 网络管理：列表、详情、创建、删除、连接容器和断开连接
- 数据卷管理：列表、详情、创建、查看关联容器和删除
- 资源监控：主机与容器指标、最近 30 分钟滚动折线图、可配置的采样间隔和历史保留策略
- 异步任务：任务状态机、SSE 事件、取消、重启恢复和过期文件清理
- 日志与审计：关键操作审计、系统日志查询、筛选和下载
- 系统管理：系统信息、运行配置、健康检查、数据库与 Compose 文件备份恢复
- Docker Hub 镜像加速：查看当前生效地址、生成目标 Docker Engine 配置，并在目标主机应用后核对生效状态
- 自保护：拦截可能停止 DockerPilot 自身容器或所属 Compose 项目的站内操作
- Light/Dark 主题：首次访问跟随系统偏好，手动选择后通过 localStorage 持久化
- 简体中文/英文界面和错误码本地化
- 支持在 AMD64 主机上通过 Docker Buildx 构建 Linux ARM64 镜像

## 技术栈

- 后端：JDK 21、Spring Boot 3.3、Spring Security、docker-java、MyBatis-Plus、SQLite、JWT
- 前端：Vue 3、TypeScript、Vite、Element Plus、Pinia、Vue Router、Monaco Editor

## 本地开发

启动后端：

```bash
cd backend
mvn spring-boot:run
```

Windows + Docker Desktop：

```powershell
# 在 backend/ 目录执行。Docker 端点可通过 docker context inspect 查看。
mvn package
$env:DOCKER_HOST='npipe:////./pipe/dockerDesktopLinuxEngine'
java -jar target/docker-pilot-backend-0.2.1.jar
```

启动前端：

```bash
cd frontend
npm ci
npm run dev
```

访问 `http://localhost:5173`。默认管理员账号为 `admin`，默认密码为 `admin123`。
可通过 `ADMIN_PASSWORD` 覆盖默认密码，首次登录后请立即修改。

## 离线部署

从 [v0.2.1 发布页](https://github.com/TH1nker2/dockerPilot/releases/tag/v0.2.1) 下载与目标主机匹配的 Linux amd64 或 arm64 安装包，使用 `SHA256SUMS.txt` 校验后解压。
在已安装 Docker Engine 和 Compose V2 的 Linux 主机上，进入解压目录并执行
`bash scripts/install.sh`，然后访问 `http://<主机 IP>:8080`。

目录权限、备份和服务管理详见 [离线部署说明](deploy/README.md)。

## 发布产物

推送发布标签后，GitHub Actions 会核对标签、项目与部署版本，再发布 Linux amd64
和 arm64 离线部署包。每个架构同时提供 ZIP 和 7z 两种格式，包内包含镜像
归档、Compose 文件、配置、校验文件、说明文档和 Linux 运维脚本，不包含
Dockerfile。

## 文档

- [架构设计](docs/architecture-design.md)
- [API 接口](docs/api.md)
- [数据库设计](docs/database.md)
- [部署说明](docs/deployment.md)
- [主题需求](docs/theme-selection-requirements.md)
- [国际化需求](docs/i18n-requirements.md)
- [UI 设计系统](docs/UI_DESIGN_SYSTEM.md)
- [用户文案规范](docs/COPY_GUIDELINES.md)
- [版本记录](CHANGELOG.md)

## 许可证

本项目采用 [MIT License](LICENSE)。
