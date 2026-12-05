# DockerPilot API（v0.1.0）

所有接口前缀 `/api/v1`，除登录与健康检查外均需 `Authorization: Bearer <token>`。

## 认证

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/auth/login` | 登录，返回 JWT |
| POST | `/auth/logout` | 登出 |
| GET | `/auth/me` | 当前用户 |
| POST | `/auth/password` | 修改密码 |

## 工作台

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/dashboard/summary` | Engine、宿主资源与容器统计汇总 |

## 容器

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/containers` | 列表（search/status/page/pageSize） |
| POST | `/containers` | 创建容器 |
| GET | `/containers/{id}` | 详情 |
| POST | `/containers/{id}/start\|stop\|restart\|pause\|resume\|kill` | 生命周期 |
| DELETE | `/containers/{id}` | 删除（force） |
| POST | `/containers/{id}/rename` | 重命名（name） |
| GET | `/containers/{id}/logs` | SSE 流式日志（tail/timestamps） |

## 镜像

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/images` | 列表 |
| GET | `/images/{id}` | 详情 |
| POST | `/images/pull` | 拉取 |
| POST | `/images/tag` | 添加 Tag |
| POST | `/images/push` | 推送 |
| DELETE | `/images/{id}` | 删除（force） |
| GET | `/images/{id}/containers` | 关联容器 |
| POST | `/images/import` | 上传 TAR 导入（multipart） |
| POST | `/images/export` | 创建导出任务 |
| GET | `/images/export/{taskId}/download` | 下载导出文件 |

## Compose

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET/POST | `/compose/projects` | 列表 / 创建 |
| GET/PUT/DELETE | `/compose/projects/{id}` | 详情 / 保存 / 删除 |
| POST | `/compose/projects/{id}/validate` | compose config 校验 |
| POST | `/compose/projects/{id}/up\|stop\|restart` | 部署 / 停止 / 重启 |
| POST | `/compose/projects/{id}/down` | Down 任务 |
| GET | `/compose/projects/{id}/logs` | 项目日志 |
| GET | `/compose/projects/{id}/containers` | 项目容器 |
| GET | `/compose/projects/{id}/versions` | 版本列表 |
| GET | `/compose/projects/{id}/versions/{no}` | 版本内容 |
| POST | `/compose/projects/{id}/versions/{no}/restore` | 恢复版本 |

## 任务与审计

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/tasks` | 任务列表 |
| GET | `/tasks/{id}` | 任务详情 |
| GET | `/tasks/{id}/events` | SSE 任务事件 |
| POST | `/tasks/{id}/cancel` | 取消任务 |
| GET | `/audit/logs` | 审计日志（module/result/page/pageSize） |

## 健康检查

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/actuator/health` | 无需认证，供容器健康检查使用 |

## 扩展管理接口

| 模块 | 接口 |
| --- | --- |
| 网络 | `GET/POST /networks`、`GET/DELETE /networks/{id}`、`GET /networks/{id}/containers`、`POST /networks/{id}/connect\|disconnect` |
| 数据卷 | `GET/POST /volumes`、`GET/DELETE /volumes/{name}`、`GET /volumes/{name}/containers` |
| 监控 | `GET /monitor/host`、`GET /monitor/host/history`、`GET /monitor/containers`、`GET /monitor/containers/{id}/history` |
| 系统 | `GET /system/info`、`GET/PUT /system/config`、`GET /system/health`、`GET /system/registry-mirrors`、`POST /system/backup`、`GET /system/backups`、`POST /system/restore` |
| 审计 | `GET /audit/logs` |
| 系统日志 | `GET /logs/system`、`GET /logs/system/download` |
| 镜像构建 | `POST /images/build` |
| 容器日志下载 | `GET /containers/{id}/logs/download` |
| Compose 导入 | `GET /compose/projects/external`、`POST /compose/projects/import-dir` |
| 容器终端 | WebSocket `/ws/containers/{id}/terminal?token=<JWT>` |

### Docker Hub 镜像加速配置

`GET /system/registry-mirrors` 返回目标 Engine 的当前状态，仅用于读取。

| 字段 | 含义 |
| --- | --- |
| `status` | `AVAILABLE` 表示成功读取，`UNREACHABLE` 表示读取失败，`UNSUPPORTED` 表示 Engine 未返回受支持的列表 |
| `endpoint`、`engineId`、`engineName` | 目标连接地址和 Engine 标识。Engine 标识可能为空 |
| `operatingSystem` | Engine 报告的操作系统，读取失败时为空 |
| `checkedAt` | ISO 8601 UTC 检查时间 |
| `mirrors` | 按 Engine 返回顺序排列的地址。空数组表示未配置，读取失败或不支持时返回 `null` |
