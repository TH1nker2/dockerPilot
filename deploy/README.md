# DockerPilot 离线部署说明（v0.1.0）

## 构建与打包（联网环境执行一次）

```bash
cd docker-pilot
docker build -f deploy/Dockerfile -t docker-pilot:0.1.0 .
docker save docker-pilot:0.1.0 -o deploy/docker-pilot.tar
```

构建产物：

- `deploy/docker-pilot.tar`：DockerPilot 镜像
- `deploy/docker-compose.yml`
- `deploy/config/application-prod.yml`
- `deploy/scripts/*.sh`

## 离线安装（目标 Linux 主机）

将整个 `deploy/` 目录拷贝到目标主机，然后执行：

```bash
cd deploy
chmod +x scripts/*.sh
./scripts/install.sh
```

安装脚本会检查 Docker、Compose V2、Docker Socket、端口 8080，生成随机 `JWT_SECRET`，使用默认管理员密码 `admin123`（可通过 `ADMIN_PASSWORD` 覆盖），加载镜像并启动。

启动后访问：`http://<服务器IP>:8080`

默认管理员账号/密码为 `admin` / `admin123`，也保存在 `.env` 的 `ADMIN_USERNAME` / `ADMIN_PASSWORD`。首次登录后请在顶栏「修改密码」中修改。

## 目录与权限

```text
deploy/
├── docker-pilot.tar
├── docker-compose.yml
├── config/application-prod.yml
├── scripts/
├── data/     # SQLite、Compose 项目文件、上传/导出文件
├── logs/     # DockerPilot 运行日志
└── .env      # JWT 密钥、管理员初始密码、Docker Socket GID
```

容器以非 root 用户 `dockerpilot` 运行，通过 `group_add: DOCKER_GID` 获得 Docker Socket 访问权限；不修改宿主机 Socket 权限，不使用 privileged。

## 常用运维

```bash
./scripts/start.sh      # 启动
./scripts/stop.sh       # 停止
./scripts/restart.sh    # 重启
./scripts/backup.sh     # 备份 data/logs/.env
./scripts/uninstall.sh  # 删除容器，保留数据
./scripts/uninstall.sh --purge  # 删除容器并彻底删除数据（危险）
```

数据目录、Compose 项目文件、上传/导出文件与日志均挂载到宿主机，容器重建不会丢失。

## GitHub Release 离线包

推送形如 `v0.1.0` 的语义化版本 tag 后，GitHub Actions 会为 Linux
`amd64` 和 `arm64v8` 分别生成 ZIP 与 7z 离线包。

每个架构包包含：

- DockerPilot 镜像归档 `docker-pilot.tar`
- `docker-compose.yml`
- `.env.example`
- 生产配置
- 安装、启动、停止、重启、日志、备份和卸载脚本
- 包内 `CHECKSUMS.txt`
- 架构与安装说明

发布包不包含 Dockerfile、源码或 Windows BAT 文件。Release 还会提供汇总的
`SHA256SUMS.txt`。
