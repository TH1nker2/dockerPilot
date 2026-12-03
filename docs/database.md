# DockerPilot 数据库设计（v0.3.0）

数据库：SQLite，默认位置 `/app/data/docker-pilot.db`（本地开发为 `./data/docker-pilot.db`）。启用 WAL、外键约束。

## 表结构

### sys_admin

管理员账号。字段：`id`、`username`（唯一）、`password_hash`（BCrypt）、`created_at`、`updated_at`、`last_login_at`、`login_fail_count`、`locked_until`。

### sys_config

系统配置键值。字段：`id`、`config_key`（唯一）、`config_value`、`description`、`updated_at`。

### sys_operation_log

操作审计。字段：`id`、`module`、`operation`、`target`、`params_summary`、`result`（SUCCESS/FAILED/ACCEPTED）、`error_msg`、`duration_ms`、`created_at`（索引）。

### sys_task

异步任务。字段：`id`、`task_type`、`task_name`、`status`（PENDING/RUNNING/SUCCESS/FAILED/CANCELLED）、`params`、`result`、`error_msg`、`progress`、`output`、`created_at`、`started_at`、`finished_at`。

### docker_compose_project

Compose 项目元数据。字段：`id`、`project_name`（唯一）、`description`、`project_dir`、`compose_file_path`、`env_file_path`、`source`、`service_count`、`last_deployed_at`、`created_at`、`updated_at`。

### docker_compose_version

Compose 文件版本。字段：`id`、`project_id`（外键）、`version_no`、`yaml_content`、`change_note`、`created_at`；`(project_id, version_no)` 唯一。

### docker_host_metric

宿主监控历史（v0.2.0 监控功能使用）。字段：`id`、`cpu_percent`、`mem_total`、`mem_used`、`disk_total`、`disk_used`、`sampled_at`（索引）。

### docker_container_metric

容器监控历史（v0.2.0 监控功能使用）。字段：`id`、`container_id`、`container_name`、`cpu_percent`、`mem_usage`、`mem_limit`、`net_rx`、`net_tx`、`block_read`、`block_write`、`pids`、`sampled_at`；`(container_id, sampled_at)` 索引。

## 持久化与清理

- 数据库、Compose 文件、上传/导出/备份文件均位于 `/app/data`，挂载到宿主机。
- 导出文件下载后自动删除；启动时清理超过 24 小时的导出文件与超过 1 小时的临时文件。
- 监控历史后续按保留策略定期清理。
