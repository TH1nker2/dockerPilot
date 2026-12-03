PRAGMA journal_mode=WAL;

CREATE TABLE IF NOT EXISTS sys_admin (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL,
    last_login_at TEXT,
    login_fail_count INTEGER NOT NULL DEFAULT 0,
    locked_until TEXT
);

CREATE TABLE IF NOT EXISTS sys_config (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    config_key TEXT NOT NULL UNIQUE,
    config_value TEXT,
    description TEXT,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS sys_operation_log (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    module TEXT NOT NULL,
    operation TEXT NOT NULL,
    target TEXT,
    params_summary TEXT,
    result TEXT NOT NULL,
    error_msg TEXT,
    duration_ms INTEGER,
    created_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_operation_log_created_at ON sys_operation_log(created_at);

CREATE TABLE IF NOT EXISTS sys_task (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    task_type TEXT NOT NULL,
    task_name TEXT,
    status TEXT NOT NULL,
    params TEXT,
    result TEXT,
    error_msg TEXT,
    progress INTEGER DEFAULT 0,
    output TEXT,
    created_at TEXT NOT NULL,
    started_at TEXT,
    finished_at TEXT
);
CREATE INDEX IF NOT EXISTS idx_task_created_at ON sys_task(created_at);

CREATE TABLE IF NOT EXISTS docker_compose_project (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    project_name TEXT NOT NULL UNIQUE,
    description TEXT,
    project_dir TEXT NOT NULL,
    compose_file_path TEXT NOT NULL,
    env_file_path TEXT,
    source TEXT NOT NULL,
    service_count INTEGER DEFAULT 0,
    last_deployed_at TEXT,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS docker_compose_version (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    project_id INTEGER NOT NULL,
    version_no INTEGER NOT NULL,
    yaml_content TEXT NOT NULL,
    change_note TEXT,
    created_at TEXT NOT NULL,
    CONSTRAINT fk_compose_version_project FOREIGN KEY (project_id) REFERENCES docker_compose_project(id)
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_compose_version ON docker_compose_version(project_id, version_no);

CREATE TABLE IF NOT EXISTS docker_host_metric (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    cpu_percent REAL,
    mem_total INTEGER,
    mem_used INTEGER,
    disk_total INTEGER,
    disk_used INTEGER,
    sampled_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_host_metric_sampled_at ON docker_host_metric(sampled_at);

CREATE TABLE IF NOT EXISTS docker_container_metric (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    container_id TEXT NOT NULL,
    container_name TEXT,
    cpu_percent REAL,
    mem_usage INTEGER,
    mem_limit INTEGER,
    net_rx INTEGER,
    net_tx INTEGER,
    block_read INTEGER,
    block_write INTEGER,
    pids INTEGER,
    sampled_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_container_metric_container_time ON docker_container_metric(container_id, sampled_at);
