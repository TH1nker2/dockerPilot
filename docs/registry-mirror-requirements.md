# DockerPilot 镜像加速配置 PRD

| 项目 | 内容 |
| --- | --- |
| 文档版本 | 0.1 |
| 状态 | 已确认 |
| 更新日期 | 2026-12-06 |
| 目标发布版本 | 待需求确认后按 SemVer 确定 |

## 1. 背景与目标

内网用户通常已有统一的镜像加速服务。部署 DockerPilot 后，管理员需要确认当前 Docker Engine 使用哪些加速地址，并把新的地址或顺序应用到目标主机。首版让管理员在一个页面查看运行配置、生成变更、按环境应用并核对结果。

本稿默认将「远程仓库 mirror」理解为 Docker Hub 拉取加速，即 Docker Engine 的 `registry-mirrors`。显式指定其他仓库域名的镜像继续使用原仓库地址。Harbor、GHCR 等任意上游仓库的镜像代理，以及部署代理缓存服务，本稿列为独立需求。 [Docker Hub 镜像加速文档](https://docs.docker.com/docker-hub/image-library/mirror)

## 2. 首版方案

**首版由管理员手动应用，DockerPilot 负责编辑、生成配置和核对生效。** DockerPilot 当前以非 root 容器运行，通过 Docker Socket 连接宿主 Engine。由 DockerPilot 直接写入宿主配置、重载服务和自动回滚需要独立的宿主管理能力。 [项目部署说明](deployment.md)

| 环境 | DockerPilot 提供的操作 | 管理员应用方式 |
| --- | --- | --- |
| Linux Docker Engine | 读取运行中的地址列表，编辑并生成配置，应用后刷新核对 | 编辑目标主机的 Docker daemon 配置并由主机管理员重载 |
| Docker Desktop | 提供同样的读取、编辑和核对流程 | 在 Docker Desktop 的 Settings → Docker Engine 修改并应用 |
| 通过远程端点连接的 Engine | 在现有连接可用时读取和核对 | 在该远程 Engine 所在主机应用，页面明确展示当前目标 |

Linux 默认配置为 `/etc/docker/daemon.json`。Rootless 或使用自定义配置文件时，应用指引以目标 Engine 的实际配置为准。`registry-mirrors` 支持 Linux daemon 重载。若同一选项还通过启动参数设置，应先处理冲突。 [Docker daemon 配置位置](https://docs.docker.com/engine/daemon/) · [dockerd 重载选项](https://docs.docker.com/reference/cli/dockerd/#configuration-reload-behavior) · [Docker Desktop 设置](https://docs.docker.com/desktop/settings-and-maintenance/settings/)

## 3. 用户流程与功能需求

入口为 **系统设置 → 镜像加速**，沿用系统设置的登录和权限控制，提供简体中文和英文。

| 编号 | 功能 | 交互与规则 |
| --- | --- | --- |
| FR-01 | 查看当前生效配置 | 显示目标 Engine、当前生效的有序地址列表和最近读取时间。明确区分未配置、读取失败和 Engine 未提供该信息。读取失败时可重试，历史结果标记为非最新。 |
| FR-02 | 编辑草稿 | 以当前列表作为编辑起点。支持新增、修改、移除和通过上移、下移按钮排序。允许清空列表。刷新运行状态保留未应用草稿，切换目标时提示放弃或保留当前编辑。 |
| FR-03 | 校验和预览 | 生成配置前校验地址。首版建议支持 HTTPS 域名或 IP、可选端口，允许使用内网地址。清理首尾空白和根路径尾斜杠后检查重复。带凭据、查询参数、片段或非根路径的地址给出行级提示。预览逐项显示新增、移除和顺序变更。 |
| FR-04 | 复制配置和查看应用指引 | 输出仅包含 `registry-mirrors` 的合法 JSON 片段，保持草稿顺序。明确引导用户将该字段合并到目标配置，保留现有其他字段。清空生成 `[]`。同时可复制变更前的字段值，用于手动恢复。 |
| FR-05 | 核对生效 | 管理员应用后点击「刷新生效状态」。根据 Engine 返回的有序列表与草稿对比，显示「已生效」「与草稿不一致」或「暂无法核对」。草稿状态与 Engine 状态分别展示，防止把复制配置误读为已生效。 |
| FR-06 | 排查拉取问题 | 生效状态仅表示 daemon 接受了地址列表。需要验证实际拉取时，引导管理员手动使用现有的拉取镜像功能。镜像来源和缓存命中需通过镜像服务日志等证据确认。 |

### 失败处理与边界

- 生成配置过程留在应用内，应用与回滚均由管理员执行。页面可复制上一份列表，但管理员应保留宿主原文件，以便在 DockerPilot 无法连接时恢复。
- 配置地址本身会影响使用该 Engine 的 Docker Hub 拉取。页面生成前提示影响范围。首版不自动下载镜像、不从应用服务器主动探测用户输入的 URL，也不依赖外网完成编辑和配置生成。
- 首版采用 HTTPS，证书信任沿用 Engine。HTTP 地址、跳过 TLS 校验、镜像服务凭据和路径前缀按实际部署需求另行评审。
- 在允许访问公网的环境中，镜像服务失败后，Docker Engine 仍可能尝试访问上游。纯内网验收以目标 Engine 的出网策略和镜像服务缓存为准。独立 Buildx builder 的 registry 配置属于另一层，首版验收使用目标 Engine 的普通镜像拉取。 [Docker Hub 镜像机制](https://docs.docker.com/docker-hub/image-library/mirror) · [BuildKit 镜像配置](https://docs.docker.com/build/buildkit/configure/#registry-mirror)

## 4. 验收标准

| 编号 | 场景 | 通过条件 |
| --- | --- | --- |
| AC-01 | 分别连接已有配置、空配置和暂不可达的 Engine | 页面准确显示有序列表、空状态和读取失败，失败状态不会显示为空配置 |
| AC-02 | 添加两条合法 HTTPS 地址，调换顺序后复制 | 预览和 JSON 与草稿顺序一致。合并并应用后，目标 Engine 返回同序列表，页面显示「已生效」 |
| AC-03 | 输入重复地址、HTTP 地址或带凭据的地址 | 非法项有对应的行级提示，无法生成可复制的配置，提示内容不回显凭据 |
| AC-04 | 清空地址并完成一次手动恢复 | 清空输出空数组，Engine 生效后显示未配置。恢复前一份列表后，重新读取顺序与原配置一致 |
| AC-05 | 未应用草稿、Engine 重载中、Engine 执行结果不同 | 分别展示未生效、暂无法核对和不一致。页面保留草稿，允许重试 |
| AC-06 | Linux Engine 与 Docker Desktop 各应用一次 | 两种环境展示对应操作指引，原配置文件中的其他字段保留。离线环境可打开页面和生成配置 |
| AC-07 | 使用受控 mirror 验证 Docker Hub 镜像拉取 | 对本地尚未缓存的测试镜像进行手动拉取，结合 mirror 服务日志核对请求实际到达 |
| AC-08 | 中文和英文、三个已巡检视口 | 390×844、768×1024、1440×900 下可完成编辑、排序、复制和核对。长 URL 与错误提示可读 |

## 5. 已确认的首版范围

| 决策 | 首版范围 | 后续扩展 |
| --- | --- | --- |
| 上游仓库 | 仅 Docker Hub | 如需 Harbor、GHCR 或其他私有仓库，请明确上游、代理产品及是否要求保留原镜像名 |
| 应用方式 | 首版手动应用并回读校验 | 如需在页面直接应用，建议先限定为显式启用的 Linux 宿主，另行确认授权方式、校验、备份、重载和回滚 |
| 地址兼容性 | HTTPS，支持内网域名或 IP 与自定义端口 | 如果已有服务依赖 HTTP、私有 CA 或路径前缀，请提供脱敏地址形态和目标 Engine 环境 |
