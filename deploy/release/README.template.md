# DockerPilot v__VERSION__ Linux __ARCH__ 离线部署包

## 包信息

- DockerPilot 版本：`v__VERSION__`
- 镜像平台：`__PLATFORM__`
- 适用系统：Linux `__ARCH__`
- 镜像格式：Docker Archive
- 部署方式：Docker Compose V2

## 包含内容

- `docker-pilot.tar`：DockerPilot v__VERSION__ 镜像
- `docker-compose.yml`：容器、端口、数据卷和环境变量配置
- `.env.example`：环境变量示例
- `config/application-prod.yml`：生产运行配置
- `scripts/install.sh`：安装并启动
- `scripts/start.sh`：启动
- `scripts/stop.sh`：停止
- `scripts/restart.sh`：重启
- `scripts/prepare-storage.sh`：准备并检查数据和日志目录权限
- `scripts/logs.sh`：查看日志
- `scripts/backup.sh`：备份数据和配置
- `scripts/uninstall.sh`：卸载容器
- `CHECKSUMS.txt`：包内文件 SHA256 校验值

本部署包不包含 Dockerfile、源码或 Windows BAT 文件。

## 环境要求

- Linux `__ARCH__`
- Docker Engine
- Docker Compose V2
- `/var/run/docker.sock`
- 可用端口 `8080`

## 安装

```bash
chmod +x scripts/*.sh
bash scripts/install.sh
```

安装脚本会加载镜像、生成 `.env`，按镜像实际运行身份初始化空的 `data/` 和 `logs/`，确认可写后启动 DockerPilot 并等待健康检查通过。

访问地址：

```text
http://<服务器IP>:8080
```

默认管理员账号为 `admin`，默认密码为 `admin123`。可通过
`ADMIN_PASSWORD=<新密码> ./scripts/install.sh` 覆盖初始密码，首次登录后
应立即修改。

已有部署如因迁移或恢复备份遇到存储权限错误，请先运行
`bash scripts/stop.sh`，备份 `data/`、`logs/` 和 `.env` 后运行
`bash scripts/prepare-storage.sh --repair-existing`，再运行
`bash scripts/start.sh`。

## 校验

```bash
sha256sum -c CHECKSUMS.txt
```

## 架构确认

```bash
docker inspect --format '{{.Os}}/{{.Architecture}}' docker-pilot:__VERSION__
```

预期输出：

```text
__PLATFORM__
```
