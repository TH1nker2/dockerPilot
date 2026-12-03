# DockerPilot 技术设计文档

**文档版本：** V1.0
**关联文档：** `DockerPilot 产品需求文档（PRD）V1.0`
**状态：** 待评审

> 本文档以 PRD 为需求基准，输出架构、模块、数据库、接口、安全与异步任务等设计，供评审确认。确认后作为后续开发的实现依据。本文档不改变 PRD 的产品定位与核心约束。

## 1. 设计目标与约束

以下约束来自 PRD，属不可违背项：

1. 完全排除 AI 功能（不引入 LLM、Agent、MCP、RAG 及任何 AI API）。
2. 管理对象是宿主机 Docker Engine，不是 DockerPilot 自身容器。
3. 单容器部署；内置 SQLite，不依赖 MySQL/Redis/RabbitMQ/Nginx。
4. 支持 Docker Compose V2 与在线 YAML 编辑；Compose 用 CLI 执行。
5. 面向内网离线运行，前端资源本地化，运行时禁止联网获取资源。
6. Docker Socket 安全为最高优先级；严禁 `chmod 666 /var/run/docker.sock`。
7. 危险操作二次确认 + 全量审计；识别并保护自身容器与自身项目。
8. 数据、Compose 文件、上传/导出/备份文件持久化，容器重建不丢失。
9. Compose 命令用 ProcessBuilder + 参数数组，严禁 Shell 字符串拼接。
10. 大文件导入导出采用流式处理，禁止整文件读入 JVM 内存。

## 2. 总体架构

### 2.1 部署架构

```text
                 内网浏览器 (Chrome / Edge)
                         |
                         | HTTP :8080
                         v
          +------------------------------+
          |         DockerPilot 容器      |
          |  Vue3 SPA (静态资源)          |
          |  Spring Boot 3 (JDK 21)      |
          |  Docker Adapter (docker-java)|
          |  Compose CLI 封装             |
          |  SQLite (/app/data)          |
          |  Docker CLI + Compose 插件    |
          +------------------------------+
               | /var/run/docker.sock
               | /app/data (compose/ 同路径挂载)
               v
          +------------------------------+
          |      宿主机 Docker Engine      |
          +------------------------------+
```

### 2.2 逻辑分层

```text
Controller 层  -> 统一参数校验 / 统一响应 / 统一异常
   |
Service 层     -> 业务编排、权限与安全校验、审计埋点
   |
Adapter 层     -> DockerAdapter（docker-java） + ComposeAdapter（CLI）
   |
Infrastructure -> SQLite / 任务调度 / 监控采样 / 文件存储
```

原则：Controller 不做业务；业务不直接依赖 docker-java 底层 API，一律经 Adapter 层；所有跨模块通用能力（审计、任务、异常）收敛到基础设施层。

## 3. 后端模块划分

包根：`com.dockerpilot`。采用模块化单体（Maven 多模块，聚合为一个 Spring Boot 应用）。

| 模块 | 包 | 职责 |
| --- | --- | --- |
| common | `common` | 统一响应、错误码、异常、工具类、常量 |
| config | `config` | 应用配置、Jackson/日期、SQLite 数据源、异步线程池 |
| security | `security` | Spring Security 认证、JWT/Session、密码哈希、登录失败限制 |
| system | `system` | 管理员、系统配置、系统信息、备份恢复 |
| docker-connection | `docker.connection` | Docker Engine 连接状态、可用性探测 |
| docker-container | `docker.container` | 容器列表、详情、生命周期、日志、创建 |
| docker-image | `docker.image` | 镜像列表、拉取/删除/Tag/推送、离线导入导出 |
| docker-network | `docker.network` | Network 列表、详情、创建/删除、连接管理 |
| docker-volume | `docker.volume` | Volume 列表、详情、创建/删除、关联容器 |
| docker-compose | `docker.compose` | Compose 项目、YAML 编辑器后端、部署操作、版本 |
| docker-logs | `docker.logs` | 容器日志流式读取、系统日志 |
| docker-monitor | `docker.monitor` | 宿主/容器指标采集、历史查询、清理 |
| task | `task` | 异步任务状态机、执行器、SSE 推送、重启恢复 |
| audit | `audit` | 操作审计记录与查询 |
| persistence | `persistence` | MyBatis-Plus Mapper、实体、SQLite 初始化 |

### 3.1 Adapter 层接口约定

`DockerAdapter` 统一封装 docker-java，暴露业务语义方法（如 `listContainers(filter)`、`startContainer(id)`），统一处理连接异常、超时与结果包装。`ComposeAdapter` 封装 Compose V2 CLI 调用，输入/输出均为受控参数数组，返回标准结果对象（exitCode、stdout、stderr、耗时）。

## 4. 数据库设计

### 4.1 通用约定

- 主键统一 `INTEGER PRIMARY KEY AUTOINCREMENT`。
- 时间统一 ISO 8601 字符串（`yyyy-MM-dd'T'HH:mm:ss.SSSXXX`）。
- JSON 使用 `TEXT` 保存。
- 关键字段 `NOT NULL`；唯一字段加 `UNIQUE`；高频查询字段建索引。
- 开启 WAL 模式、`foreign_keys=ON`、合理 `busy_timeout`。
- Docker Engine 已有的容器/镜像/网络/卷信息以 Engine 为准，不落库保存完整资源。

### 4.2 表结构

**sys_admin（管理员）**

| 字段 | 类型 | 约束 |
| --- | --- | --- |
| id | INTEGER | PK |
| username | TEXT | NOT NULL, UNIQUE |
| password_hash | TEXT | NOT NULL（BCrypt） |
| created_at | TEXT | NOT NULL |
| updated_at | TEXT | NOT NULL |
| last_login_at | TEXT | |
| login_fail_count | INTEGER | NOT NULL DEFAULT 0 |
| locked_until | TEXT | |

**sys_config（系统配置）**

| 字段 | 类型 | 约束 |
| --- | --- | --- |
| id | INTEGER | PK |
| config_key | TEXT | NOT NULL, UNIQUE |
| config_value | TEXT | |
| description | TEXT | |
| updated_at | TEXT | NOT NULL |

**sys_operation_log（审计日志）**

| 字段 | 类型 | 约束 |
| --- | --- | --- |
| id | INTEGER | PK |
| module | TEXT | NOT NULL |
| operation | TEXT | NOT NULL |
| target | TEXT | |
| params_summary | TEXT | 脱敏后摘要 |
| result | TEXT | NOT NULL（SUCCESS/FAILED） |
| error_msg | TEXT | |
| duration_ms | INTEGER | |
| created_at | TEXT | NOT NULL, INDEX |

**sys_task（异步任务）**

| 字段 | 类型 | 约束 |
| --- | --- | --- |
| id | INTEGER | PK |
| task_type | TEXT | NOT NULL |
| task_name | TEXT | |
| status | TEXT | NOT NULL（PENDING/RUNNING/SUCCESS/FAILED/CANCELLED） |
| params | TEXT | JSON |
| result | TEXT | JSON |
| error_msg | TEXT | |
| progress | INTEGER | DEFAULT 0 |
| output | TEXT | 执行输出摘要 |
| created_at | TEXT | NOT NULL, INDEX |
| started_at | TEXT | |
| finished_at | TEXT | |

**docker_compose_project（Compose 项目）**

| 字段 | 类型 | 约束 |
| --- | --- | --- |
| id | INTEGER | PK |
| project_name | TEXT | NOT NULL, UNIQUE |
| description | TEXT | |
| project_dir | TEXT | NOT NULL（规范化后的受控路径） |
| compose_file_path | TEXT | NOT NULL |
| env_file_path | TEXT | |
| source | TEXT | NOT NULL（CREATED/IMPORTED/EXTERNAL） |
| service_count | INTEGER | DEFAULT 0 |
| last_deployed_at | TEXT | |
| created_at | TEXT | NOT NULL |
| updated_at | TEXT | NOT NULL |

**docker_compose_version（Compose 文件历史版本）**

| 字段 | 类型 | 约束 |
| --- | --- | --- |
| id | INTEGER | PK |
| project_id | INTEGER | NOT NULL, FK -> docker_compose_project.id |
| version_no | INTEGER | NOT NULL |
| yaml_content | TEXT | NOT NULL |
| change_note | TEXT | |
| created_at | TEXT | NOT NULL |

`UNIQUE(project_id, version_no)`。

**docker_host_metric（宿主机指标）**

| 字段 | 类型 | 约束 |
| --- | --- | --- |
| id | INTEGER | PK |
| cpu_percent | REAL | |
| mem_total | INTEGER | |
| mem_used | INTEGER | |
| disk_total | INTEGER | |
| disk_used | INTEGER | |
| sampled_at | TEXT | NOT NULL, INDEX |

**docker_container_metric（容器指标）**

| 字段 | 类型 | 约束 |
| --- | --- | --- |
| id | INTEGER | PK |
| container_id | TEXT | NOT NULL |
| container_name | TEXT | |
| cpu_percent | REAL | |
| mem_usage | INTEGER | |
| mem_limit | INTEGER | |
| net_rx | INTEGER | |
| net_tx | INTEGER | |
| block_read | INTEGER | |
| block_write | INTEGER | |
| pids | INTEGER | |
| sampled_at | TEXT | NOT NULL |

`INDEX(container_id, sampled_at)`；历史数据按 `sampled_at` 定期清理。

## 5. 安全设计

### 5.1 认证与会话

- 密码 BCrypt 哈希存储，登录接口对用户名与密码失败做统一响应，防止枚举。
- 登录失败次数限制（如 5 次后锁定一段时间），锁定窗口可配置。
- 登录会话使用无状态 JWT + 服务端签发密钥，设置合理有效期；登出后 Token 失效（黑名单或刷新机制）。
- 修改密码后使旧会话全部失效（记录密码修改时间戳，签发 Token 携带版本号校验）。
- 所有 `/api/**` 管理接口强制认证，静态资源与登录接口除外。

### 5.2 Docker Socket 安全

- 通过挂载 `/var/run/docker.sock` 访问宿主 Engine，不改 Socket 权限。
- 容器以非 root 用户运行应用进程，通过镜像内预置的 docker 组/最小权限策略访问 Socket；不使用 privileged。
- 管理端口默认仅监听内网，部署文档明确不可暴露到公网。
- PRD 明确风险提示：挂载 Socket 本身意味着高宿主机权限，容器隔离不抵消该风险。

### 5.3 自身容器与自身项目保护

- 启动时通过 Socket 内环境标识（如容器名/镜像名/Hostname）识别 DockerPilot 自身容器 ID。
- 对自身容器默认禁止停止/删除/强制删除；自身 Compose 项目默认禁止删除。
- 若后续提供升级/卸载，走独立且二次确认的维护流程。

### 5.4 危险操作二次确认

强制停止、删除容器、删除镜像、删除 Network、删除 Volume、Compose Down、删除 Compose 项目、删除持久化数据，前端二次确认 + 后端服务端再次校验（不能仅靠前端）。

### 5.5 路径与文件安全

- Compose 项目目录统一在 `/app/data/compose/` 下，路径规范化（`Path.normalize()`）后校验必须位于项目根内。
- 上传文件限制大小与类型，写临时目录，流式处理，完成后清理。
- Compose YAML 视作可执行配置：对 privileged、宿主机目录挂载、`network_mode: host` 等高危项做解析检测与风险提示。

### 5.6 审计

审计不记录密码、Token 及完整敏感环境变量；参数做脱敏摘要。关键写操作（创建/删除/部署/配置修改）强制落审计。

## 6. 异步任务设计

### 6.1 任务类型

镜像导入、镜像导出、镜像构建、Compose 部署、Compose 删除、备份与恢复。

### 6.2 状态机

```text
PENDING -> RUNNING -> SUCCESS
                  \-> FAILED
                  \-> CANCELLED
```

任务入 SQLite；执行由线程池驱动；浏览器通过 SSE 订阅任务进度与输出。

### 6.3 重启恢复

应用启动时扫描 `PENDING`/`RUNNING` 任务：无副作用的标记为 `FAILED`（中断），有可安全续跑能力的（如镜像导入导出）提供重试入口；绝不假定 Docker 操作可自动续跑。

## 7. Docker 管理设计

- 容器/镜像/网络/卷：走 docker-java，经 `DockerAdapter` 统一封装。
- Compose：走 `ComposeAdapter`，用 `ProcessBuilder` + 参数数组调用 Docker Compose V2 CLI；命令白名单（config/up/stop/restart/down/ps/logs），工作目录固定到项目目录；限制超时；捕获输出与错误码。
- Docker Engine 不可用时：全局降级，工作台展示连接异常，管理接口返回明确错误，不崩溃；恢复后自动重连（心跳探测）。

## 8. 日志与监控设计

### 8.1 容器日志

使用 Docker API 的流式日志（`follow`），经 SSE 推送到浏览器，支持时间范围、关键词过滤、暂停/继续、下载；不做整段内存缓存。

### 8.2 系统日志

DockerPilot 自身日志写 `/app/logs/`，持久化到宿主机；提供查看、搜索、下载接口（基于滚动日志文件）。

### 8.3 监控

- 实时数据：Docker Stats API。
- 历史数据：SQLite，默认采样间隔 10 秒、保留 7 天，均可配置。
- 独立采样线程定时采集，批量写入；按保留策略定时清理，防止库无限增长。

## 9. 前端架构

技术：Vue3 + TypeScript + Vite + Element Plus + Pinia + Vue Router + ECharts + Monaco Editor。

目录结构：

```text
frontend/src/
├── api/           # 按模块封装的接口调用
├── components/    # 通用组件（数据表格、状态标签、确认弹窗等）
├── views/         # 页面（工作台/容器/镜像/Compose/网络/卷/监控/任务/日志/设置）
├── stores/        # Pinia（认证、系统信息、连接状态）
├── router/        # 路由与登录守卫
├── layouts/       # 后台布局（左侧菜单 + 顶部导航）
└── utils/         # 请求封装、异常提示、格式化
```

约定：统一 axios 封装与错误提示；统一加载态；统一表格规范；响应式适配常见分辨率；登录态失效统一跳转登录页。

## 10. 离线部署与交付

### 10.1 Dockerfile 策略

- 前端：Node 多阶段构建静态资源。
- 后端：Maven 多阶段构建 Spring Boot 可执行 jar。
- 运行镜像内预置 Docker CLI 与 Compose V2 插件（镜像构建时固化，保证与宿主 Engine 兼容并在离线环境可用）。
- 运行用户非 root；`/app/data`、`/app/logs` 作为持久化卷挂载点。

### 10.2 交付包

```text
docker-pilot-release/
├── docker-pilot.tar
├── docker-compose.yml
├── config/application-prod.yml
├── scripts/{install,start,stop,restart,uninstall,backup}.sh
├── data/  logs/  README.md
```

安装脚本按 PRD 8.3 做环境自检（Docker、Compose V2、Socket、目录权限、端口占用），再 `docker load` 与 `docker compose up -d`。

## 11. API 清单（REST，前缀 /api/v1）

| 模块 | 接口 |
| --- | --- |
| 认证 | `POST /auth/login`、`POST /auth/logout`、`GET /auth/me`、`POST /auth/password` |
| 工作台 | `GET /dashboard/summary` |
| 容器 | `GET /containers`、`POST /containers`、`GET /containers/{id}`、`POST /containers/{id}/start\|stop\|restart\|pause\|resume`、`DELETE /containers/{id}`、`POST /containers/{id}/rename`、`GET /containers/{id}/logs`(SSE) |
| 镜像 | `GET /images`、`GET /images/{id}`、`POST /images/pull`、`POST /images/tag`、`POST /images/push`、`DELETE /images/{id}`、`GET /images/{id}/containers`、`POST /images/import`、`POST /images/export`、`GET /images/export/{taskId}/download`、`POST /images/build` |
| Network | `GET /networks`、`POST /networks`、`GET /networks/{id}`、`DELETE /networks/{id}`、`GET /networks/{id}/containers`、`POST /networks/{id}/connect`、`POST /networks/{id}/disconnect` |
| Volume | `GET /volumes`、`POST /volumes`、`GET /volumes/{name}`、`DELETE /volumes/{name}`、`GET /volumes/{name}/containers` |
| Compose | `GET /compose/projects`、`POST /compose/projects`、`GET /compose/projects/{id}`、`PUT /compose/projects/{id}`、`DELETE /compose/projects/{id}`、`GET /compose/projects/{id}/services`、`GET /compose/projects/{id}/containers`、`GET /compose/projects/{id}/logs`、`POST /compose/projects/{id}/validate`、`POST /compose/projects/{id}/up\|stop\|restart\|down`、`GET /compose/projects/{id}/versions`、`POST /compose/projects/{id}/versions/{no}/restore`、`POST /compose/projects/import` |
| 任务 | `GET /tasks`、`GET /tasks/{id}`、`GET /tasks/{id}/events`(SSE)、`POST /tasks/{id}/cancel` |
| 日志 | `GET /logs/system`、`GET /logs/system/download` |
| 监控 | `GET /monitor/host`、`GET /monitor/host/history`、`GET /monitor/containers/{id}/stats`、`GET /monitor/containers/{id}/history` |
| 系统 | `GET /system/info`、`GET /system/config`、`PUT /system/config`、`POST /system/backup`、`POST /system/restore` |
| 审计 | `GET /audit/logs` |

## 12. 目录结构总览

```text
docker-pilot/
├── backend/                 # Maven 多模块后端
├── frontend/                # Vue3 前端
├── deploy/                  # Dockerfile、docker-compose.yml、scripts
├── docs/                    # 设计文档、数据库说明、API 文档、部署文档
└── README.md
```

## 13. 开发计划（六阶段）

| 阶段 | 内容 | 主要验收 |
| --- | --- | --- |
| 一 | 项目骨架、登录认证、Docker Engine 连接 | 可登录、可连接 Engine、异常态展示 |
| 二 | 工作台、容器列表/生命周期/详情/日志 | 容器 CRUD 与流式日志可用 |
| 三 | 镜像管理、离线导入导出、异步任务框架 | 大文件流式导入导出、任务可查可恢复 |
| 四 | Compose V2 管理、在线 YAML 编辑器 | 项目创建/部署/停止/删除、版本与 Diff |
| 五 | Network、Volume、资源监控 | 网络/卷管理、宿主与容器指标与历史 |
| 六 | 系统设置、安全加固、离线部署与验收 | 按 PRD 第十三章全项验收 |

每阶段完成先代码检查 + 单元测试，再进入下一阶段。

## 14. 风险与待确认项

1. 开发环境缺口：当前沙箱 `java`/`mvn`/`npm` 不在 PATH，且沙箱访问 Docker Engine 命名管道受限。方案：优先在沙箱内安装 JDK 21/Maven/Node 工具链并申请 Docker 访问授权；或由用户在本机自行执行构建与联调命令。
2. Docker Socket 权限策略：非 root 运行 + Socket 访问的最小权限实现需在镜像构建阶段验证（不同宿主机 docker 组 GID 可能不同），属于实现期需实测项。
3. 自身容器识别：识别依据（容器名/镜像名/标签）需在部署脚本中固化，避免误判。
4. Compose CLI 与宿主 Engine 版本兼容：随镜像固化的 Docker CLI/Compose 插件版本需与目标宿主版本做兼容测试。
