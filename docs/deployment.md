# DockerPilot 部署说明（v0.1.0）

详细离线部署步骤见 [deploy/README.md](../deploy/README.md)。

## 部署形态

- 单容器运行：Spring Boot + 前端静态资源 + Docker CLI + Compose V2
- 数据持久化：`./data`（SQLite、Compose 项目文件、上传/导出文件）
- 日志持久化：`./logs`
- 通过 `/var/run/docker.sock` 管理宿主机 Docker Engine

## 安全要点

- 容器以非 root 用户 `dockerpilot` 运行，使用 `group_add: DOCKER_GID` 获取 Socket 访问权限
- 不修改宿主机 Socket 权限，不使用 privileged
- `JWT_SECRET` 由安装脚本随机生成并写入 `.env`
- 管理员默认密码为 `admin123`（可通过 `ADMIN_PASSWORD` 覆盖），首次登录后请立即修改
- DockerPilot 自身容器与自身 Compose 项目默认禁止停止/删除
- 建议仅在内网开放 8080 端口

## 配置 Docker Hub 镜像加速

在「系统设置 → 镜像加速」查看目标 Engine 的生效地址。编辑和排序后复制生成的 JSON，将 `registry-mirrors` 合并到目标 Engine 当前使用的配置。保留其他字段，应用前备份并校验原配置。Linux 宿主由管理员重载 Docker，Docker Desktop 在 Docker Engine 设置中应用配置。

回到 DockerPilot 刷新并核对地址和顺序。需要确认实际拉取是否经过加速服务时，请拉取目标 Engine 上尚未缓存的 Docker Hub 镜像，并核对服务日志。 [镜像加速需求](registry-mirror-requirements.md)

## 构建与交付

```bash
cd docker-pilot
docker build -f deploy/Dockerfile -t docker-pilot:0.2.1 .
docker save docker-pilot:0.2.1 -o deploy/docker-pilot.tar
```

将 `deploy/` 整个目录拷贝到目标主机，执行 `scripts/install.sh`。

## ARM64 交叉构建

在 amd64 主机上可使用 Docker Buildx 生成 Linux ARM64 镜像：

```bash
docker buildx build \
  --platform linux/arm64 \
  -f deploy/Dockerfile \
  -t docker-pilot:0.2.1 \
  --output type=docker,dest=deploy/docker-pilot-arm64.tar \
  .
```
