export default {
  common: {
    confirm: 'Confirm',
    cancel: 'Cancel',
    save: 'Save',
    delete: 'Delete',
    refresh: 'Refresh',
    query: 'Search',
    create: 'Create',
    close: 'Close',
    search: 'Search',
    actions: 'Actions',
    status: 'Status',
    name: 'Name',
    detail: 'Details',
    loading: 'Loading',
    noData: 'No data',
    success: 'Success',
    failed: 'Failed'
  },
  menu: {
    dashboard: 'Dashboard',
    containers: 'Containers',
    containerList: 'Container List',
    images: 'Images',
    imageList: 'Image List',
    compose: 'Compose',
    composeList: 'Projects',
    networks: 'Networks',
    networkList: 'Network List',
    volumes: 'Volumes',
    volumeList: 'Volume List',
    monitor: 'Monitoring',
    monitorHost: 'Host Monitoring',
    tasks: 'Tasks',
    logs: 'Audit Logs',
    settings: 'Settings'
  },
  header: {
    changePassword: 'Change Password',
    logout: 'Sign Out',
    themeLight: 'Switch to light theme',
    themeDark: 'Switch to dark theme',
    language: 'Language'
  },
  login: {
    title: 'DockerPilot',
    username: 'Username',
    password: 'Password',
    usernamePlaceholder: 'Enter username',
    passwordPlaceholder: 'Enter password',
    submit: 'Sign In',
    success: 'Signed in successfully',
    required: 'Please enter username and password'
  },
  theme: {
    light: 'Light',
    dark: 'Dark'
  },
  language: {
    zh: '简体中文',
    en: 'English'
  },
  ui: {
    '容器总数': 'Containers',
    '运行中': 'Running',
    '已停止': 'Stopped',
    '镜像': 'Images',
    '网络': 'Networks',
    '数据卷': 'Volumes',
    '已连接': 'Connected',
    '连接异常': 'Disconnected',
    'Docker Engine': 'Docker Engine',
    'Engine': 'Engine',
    'API': 'API',
    '操作系统': 'OS',
    '系统版本': 'OS Version',
    '架构': 'Architecture',
    '内核': 'Kernel',
    'CPU 核数': 'CPU Cores',
    '刷新时间': 'Refreshed At',
    '资源使用': 'Resource Usage',
    'CPU': 'CPU',
    '内存': 'Memory',
    '磁盘': 'Disk',
    '近期异常退出': 'Recent Abnormal Exits',
    '容器': 'Container',
    '状态': 'Status',
    '操作': 'Actions',
    '查看': 'View',
    '暂无异常退出容器': 'No abnormal exits',
    '快捷入口': 'Quick Actions',
    '容器管理': 'Containers',
    '镜像管理': 'Images',
    'Compose 管理': 'Compose',
    '任务中心': 'Tasks',
    '全部状态': 'All Statuses',
    '等待中': 'Pending',
    '执行中': 'Running',
    '成功': 'Success',
    '失败': 'Failed',
    '已取消': 'Cancelled',
    '查询': 'Search',
    '刷新': 'Refresh',
    '自动刷新': 'Auto Refresh',
    'ID': 'ID',
    '类型': 'Type',
    '任务': 'Task',
    '进度': 'Progress',
    '创建时间': 'Created At',
    '输出': 'Output',
    '下载': 'Download',
    '按名称 / ID / 镜像搜索': 'Search by name / ID / image',
    '已退出': 'Exited',
    '已创建': 'Created',
    '已暂停': 'Paused',
    '重启中': 'Restarting',
    '创建容器': 'Create Container',
    '名称': 'Name',
    '端口': 'Ports',
    'Compose 项目': 'Compose Project',
    '详情': 'Details',
    '日志': 'Logs',
    '终端': 'Terminal',
    '启动': 'Start',
    '停止': 'Stop',
    '重启': 'Restart',
    '重命名': 'Rename',
    '暂停': 'Pause',
    '恢复': 'Resume',
    '删除': 'Delete',
    '容器名称': 'Container Name',
    'Entrypoint': 'Entrypoint',
    '启动命令': 'Command',
    '环境变量': 'Environment',
    '端口映射': 'Port Mappings',
    '挂载': 'Volumes',
    '重启策略': 'Restart Policy',
    '特权模式': 'Privileged',
    'DNS': 'DNS',
    'CPU 限制': 'CPU Limit',
    '内存限制（MB）': 'Memory Limit (MB)',
    '容器详情': 'Container Details',
    '克隆 / 重建': 'Clone / Recreate',
    '命令': 'Command',
    '容器日志': 'Container Logs',
    '关键词过滤': 'Keyword Filter',
    '下载日志': 'Download Logs',
    '关闭': 'Close',
    '暂无日志输出': 'No log output',
    '重命名容器': 'Rename Container',
    '新名称': 'New Name',
    '容器终端': 'Container Terminal',
    '不自动重启': 'No',
    '总是重启': 'Always',
    '除非手动停止': 'Unless Stopped',
    '失败时重启': 'On Failure'
    ,'按镜像 ID / 标签搜索': 'Search by image ID / tag'
    ,'容器数': 'Containers'
    ,'拉取镜像': 'Pull Image'
    ,'构建镜像': 'Build Image'
    ,'导入镜像': 'Import Image'
    ,'导出所选': 'Export Selected'
    ,'大小': 'Size'
    ,'关联容器': 'Containers Using'
    ,'仓库地址': 'Repository'
    ,'目标仓库': 'Target Repository'
    ,'拉取': 'Pull'
    ,'推送镜像': 'Push Image'
    ,'推送': 'Push'
    ,'镜像名称': 'Image Name'
    ,'Dockerfile': 'Dockerfile'
    ,'构建上下文': 'Build Context'
    ,'选择上下文 tar': 'Select Context TAR'
    ,'开始构建': 'Start Build'
    ,'镜像详情': 'Image Details'
    ,'标签': 'Tags'
    ,'摘要': 'Digest'
    ,'作者': 'Author'
    ,'暂无容器使用该镜像': 'No containers use this image'
    ,'任务进度': 'Task Progress'
    ,'下载导出文件': 'Download Export'
    ,'确定': 'OK'
  }
}
