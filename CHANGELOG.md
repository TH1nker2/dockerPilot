# Changelog

## v0.1.0 - 2026-12-04

当前代码基线整合了 DockerPilot 已完成的全部功能，并统一使用 `v0.1.0` 作为版本号。

### 功能

- 登录认证、JWT 会话、登录失败锁定和管理员密码修改
- Docker 工作台与宿主资源概览
- 容器生命周期、创建、详情、日志、终端和克隆重建
- 镜像拉取、Tag、推送、导入、导出、构建和关联容器
- Compose 项目创建、导入、编辑、校验、部署、版本 Diff 与恢复
- 网络与数据卷管理
- 主机及容器监控、SQLite 历史和采样策略
- 异步任务、审计日志和系统日志
- 系统健康检查、配置管理及备份恢复
- Light / Dark 主题与中英文国际化
- 自身容器和自身 Compose 项目保护

### 工程

- 版本号统一为 `v0.1.0`
- 更新 Maven、前端、Docker、Compose 与文档版本
- 支持通过 Docker Buildx 构建 Linux ARM64 镜像
- 新增 tag 触发的 amd64 与 arm64v8 双架构 Release workflow
- Release 同时提供 ZIP 和 7z 离线部署包
- 版本管理从当前基线重新开始
