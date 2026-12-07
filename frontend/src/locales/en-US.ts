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
    yes: 'Yes',
    no: 'No',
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
    account: 'Account menu',
    changePassword: 'Change Password',
    logout: 'Sign Out',
    themeLight: 'Switch to light theme',
    themeDark: 'Switch to dark theme',
    language: 'Language'
  },
  shell: {
    primaryNavigation: 'Primary navigation',
    groupOperate: 'Overview',
    groupBuild: 'Resources',
    groupObserve: 'Observe',
    groupGovern: 'Govern',
    openNavigation: 'Open navigation',
    closeNavigation: 'Close navigation'
  },
  login: {
    title: 'DockerPilot',
    storyTitle: 'Manage Docker from one place.',
    storyBody: 'Manage containers, images, and Compose projects.',
    subtitle: 'Sign in to continue.',
    username: 'Username',
    password: 'Password',
    usernamePlaceholder: 'Enter username',
    passwordPlaceholder: 'Enter password',
    submit: 'Sign In',
    success: 'Signed in successfully',
    required: 'Please enter username and password'
  },
  dashboard: {
    title: 'Resource overview',
    hostStatus: 'Docker Engine',
    awaitingSample: 'Waiting for data'
  },
  password: {
    oldPassword: 'Current password',
    newPassword: 'New password',
    confirmPassword: 'Confirm new password',
    required: 'Enter your current and new password',
    mismatch: 'The new passwords do not match',
    changed: 'Password changed. Sign in again.'
  },
  terminal: {
    closed: '[Connection closed]',
    error: '[Connection error]'
  },
  container: {
    imageRequired: 'Enter an image',
    created: 'Container created',
    stopConfirm: 'Stop container {name}?',
    deleteConfirm: 'Force delete container {name}? This cannot be undone.',
    actionSuccess: '{action} completed',
    nameRequired: 'Enter a new name',
    renamed: 'Container renamed',
    logsStarted: 'Log download started',
    logsFailed: 'Unable to download logs',
    imagePlaceholder: 'Example: library/alpine:3.20',
    envPlaceholder: 'One per line, for example KEY=VALUE',
    portsPlaceholder: 'One per line, for example 8080:80/tcp',
    bindsPlaceholder: 'One per line, for example /host/path:/container/path',
    networkPlaceholder: 'bridge by default',
    dnsPlaceholder: 'One per line, for example 8.8.8.8',
    cpuPlaceholder: 'Core count, for example 1.5',
    memoryPlaceholder: 'For example 512',
    privilegedWarning: 'Privileged mode and host directory mounts are high-risk. Verify the configuration source.'
  },
  image: {
    repositoryRequired: 'Enter an image repository',
    pulled: 'Image pulled',
    targetRequired: 'Enter a target repository',
    pushed: 'Image pushed',
    tagged: 'Tag added',
    deleteConfirm: 'Delete image {name}? This cannot be undone.',
    dangerTitle: 'Confirm destructive action',
    deleted: 'Image deleted',
    noTagToExport: 'The selected image has no tags to export',
    importCreated: 'Import task created',
    buildRequired: 'Enter an image name and select a build context TAR',
    downloadStarted: 'Download started',
    downloadFailed: 'Download failed',
    pullRepositoryPlaceholder: 'For example library/alpine',
    tagRepositoryPlaceholder: 'For example team/my-image',
    pushRepositoryPlaceholder: 'For example registry.example.com/team/app',
    buildTagPlaceholder: 'For example team/my-app:1.0.0',
    offlineBuildWarning: 'Offline builds do not pull base images. Make sure they are available locally.'
  },
  compose: {
    dirRequired: 'Enter a project name and directory',
    dirImported: 'Directory imported',
    fileRequired: 'Enter a project name and select a Compose file',
    imported: 'Project imported',
    nameRequired: 'Enter a project name',
    yamlRequired: 'Enter Compose YAML',
    created: 'Project created',
    deleteConfirm: 'Stop and delete the containers and networks for {name}? This cannot be undone.',
    dangerTitle: 'Confirm destructive action',
    deleted: 'Project deleted',
    saveSuccess: 'Changes saved as a new version',
    stopSuccess: 'Project stopped',
    restartSuccess: 'Project restarted',
    restorePrompt: 'Restore Compose YAML to version v{version}? A new version will be created.',
    restoreTitle: 'Restore version',
    restoreAction: 'Restore',
    restored: 'Version restored',
    noVersions: 'No versions',
    noOutput: 'No output',
    noLogs: 'No logs',
    namePlaceholder: 'Lowercase letters, numbers, underscores, and hyphens only',
    envPlaceholder: 'Optional, one KEY=VALUE per line',
    selectComposeFile: 'Select a .yml or .yaml file',
    dirPlaceholder: 'Directory under data/compose',
    externalReadonlyWarning: 'External projects were created by the Docker CLI and are read-only.',
    downWarning: 'Containers and networks will be stopped and deleted. Persistent volumes are kept.',
    deleteWarning: 'Compose down will run and the project record will be deleted. This cannot be undone.',
    removeAnonymousVolumes: 'Also remove anonymous volumes (-v)',
    deleteFiles: 'Delete the project directory'
  },
  network: {
    nameRequired: 'Enter a network name',
    created: 'Network created',
    deleteConfirm: 'Delete network {name}?',
    dangerTitle: 'Confirm destructive action',
    deleted: 'Network deleted',
    containerRequired: 'Select a container',
    connected: 'Container connected',
    disconnectConfirm: 'Disconnect this container from the network?',
    operationTitle: 'Confirm action',
    disconnected: 'Container disconnected'
  },
  volume: {
    nameRequired: 'Enter a volume name',
    created: 'Volume created',
    deleteConfirm: 'Delete volume {name}? Its data cannot be recovered.',
    dangerTitle: 'Confirm destructive action',
    deleted: 'Volume deleted',
    inUse: 'The volume is in use by a container',
    forceDeleteTitle: 'Force delete',
    forceDeleteConfirm: 'The volume is in use. Force delete it?',
    forceDeleted: 'Volume force deleted',
    deleteFailed: 'Unable to delete the volume'
  },
  monitor: {
    loadFailed: 'Unable to load monitoring data',
    cpuLegend: 'CPU %',
    memoryPercentLegend: 'Memory %',
    memoryMbLegend: 'Memory MB'
  },
  task: {
    downloadStarted: 'Download started',
    downloadFailed: 'Download failed'
  },
  mirrors: {
    title: 'Registry Mirrors',
    running: 'Active configuration',
    refresh: 'Refresh active configuration',
    checkedAt: 'Last checked at {time}',
    unreachable: 'Docker Engine could not be reached. Check the connection and retry.',
    unsupported: 'This Engine did not report a mirror list.',
    reading: 'Reading registry mirrors…',
    stale: 'Showing the last successfully read list.',
    targetChanged: 'The target Engine changed. The previous target’s draft was kept.',
    empty: 'No registry mirrors are configured.',
    unverified: 'Unable to verify',
    applied: 'Applied',
    different: 'Differs from draft',
    draft: 'Configuration draft',
    add: 'Add address',
    emptyDraft: 'An empty list clears the registry mirrors.',
    address: 'Registry mirror address {index}',
    moveUp: 'Move up',
    moveDown: 'Move down',
    duplicate: 'This address is already in the list.',
    invalid: 'Enter an HTTPS address with an optional port. Omit paths, credentials, query strings, and fragments.',
    preview: 'Preview changes',
    added: 'Add {address}',
    removed: 'Remove {address}',
    reordered: 'Change the order of existing addresses.',
    noChanges: 'The addresses and order are unchanged.',
    noBaseline: 'Read the active configuration to compare changes.',
    impact: 'Once applied, this list will be used for Docker Hub pulls on the target Engine.',
    copyConfig: 'Copy configuration',
    previous: 'Previous configuration',
    copyPrevious: 'Copy previous configuration',
    copied: 'Configuration copied.',
    copyManually: 'Automatic copy is unavailable. Select and copy the configuration above.',
    apply: 'Apply to the target Docker Engine',
    desktopStep: 'In the target Docker Desktop, open Settings → Docker Engine and back up the existing configuration.',
    engineStep: 'Back up the target host’s active daemon.json. A standard Linux installation typically uses /etc/docker/daemon.json.',
    desktopApply: 'Merge the generated field into the JSON, keep the other fields, and select Apply & restart.',
    engineApply: 'Merge the generated field into the JSON and keep the other fields. Have the host administrator validate the configuration and reload Docker.',
    verifyStep: 'Select Refresh active configuration to verify the addresses and order. Apply the previous configuration to roll back.',
    pullCheck: 'To check which mirror served a pull, pull a Docker Hub image that is absent locally and check the mirror service logs.'
  },
  settings: {
    configSaved: 'Configuration saved',
    backupCreated: 'Backup created: {name}',
    downloadStarted: 'Download started',
    downloadFailed: 'Download failed',
    restorePrompt: 'Restore will replace the current database and Compose files. Restart DockerPilot afterward. Continue?',
    dangerTitle: 'Confirm destructive action',
    restoreAction: 'Upload and restore',
    restoreSuccess: 'Backup uploaded. Restart DockerPilot to apply it.',
    restartHint: 'Restart DockerPilot after uploading a backup.'
  },
  status: {
    running: 'Running',
    exited: 'Exited',
    created: 'Created',
    paused: 'Paused',
    restarting: 'Restarting',
    dead: 'Failed',
    up: 'Healthy',
    down: 'Unavailable',
    warn: 'Needs attention',
    pending: 'Pending',
    success: 'Success',
    failed: 'Failed',
    cancelled: 'Cancelled',
    accepted: 'Accepted',
    imported: 'Imported',
    external: 'External project'
  },
  health: {
    docker: 'Docker Engine',
    compose: 'Docker Compose',
    database: 'SQLite',
    disk: 'Disk space',
    dataDir: 'Data directory',
    tasks: 'Task queue',
    jwt: 'JWT key',
    version: 'Version {version}',
    timeout: 'Command timed out',
    checkTimeout: 'Health check timed out',
    checkUnavailable: 'Health check is unavailable',
    available: '{free} GB available / {total} GB total',
    taskBacklog: 'Pending or running tasks: {count}',
    tasksUnavailable: 'Task status is unavailable',
    jwtValid: 'Length is valid',
    jwtTooShort: 'The key must be at least 32 characters'
  },
  restartPolicy: {
    no: 'No restart',
    always: 'Always',
    'unless-stopped': 'Unless stopped',
    'on-failure': 'On failure'
  },
  theme: {
    light: 'Light',
    dark: 'Dark'
  },
  language: {
    zh: '简体中文',
    en: 'English',
    zhShort: '中',
    enShort: 'EN'
  },
  error: {
    generic: 'The action failed. Try again later',
    network: 'Unable to connect to the server. Try again later',
    downloadFailed: 'Download failed. Try again later',
    logRequestFailed: 'Unable to load logs. Try again later',
    '400': 'Please check the entered information',
    '401': 'Not signed in or session expired',
    '403': 'This account cannot perform this action',
    '404': 'This item no longer exists',
    '409': 'The current state has changed. Refresh and try again',
    '500': 'The action failed. Try again later',
    '1001': 'Invalid username or password',
    '1002': 'Account locked, please try again later',
    '2001': 'Docker is unavailable. Check the service status'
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
    '宿主机信息': 'Docker Information',
    'Docker 版本': 'Docker Version',
    '操作系统': 'OS',
    '系统版本': 'OS Version',
    '架构': 'Architecture',
    'CPU 核数': 'CPU Cores',
    '刷新时间': 'Refreshed At',
    '资源使用': 'Resource Usage',
    'CPU': 'CPU',
    '内存': 'Memory',
    '磁盘': 'Disk',
    '等待数据': 'Waiting for data',
    '镜像标签': 'Image Tag',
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
    ,'该模块将在后续阶段实现': 'This module will be implemented in a later phase'
    ,'全屏编辑': 'Fullscreen'
    ,'退出全屏': 'Exit Fullscreen'
    ,'网络名称': 'Network Name'
    ,'驱动': 'Driver'
    ,'创建网络': 'Create Network'
    ,'连接容器': 'Connect Container'
    ,'暂无关联容器': 'No attached containers'
    ,'断开': 'Disconnect'
    ,'连接容器到网络': 'Connect Container to Network'
    ,'选择容器': 'Select Container'
    ,'连接': 'Connect'
    ,'数据卷名称': 'Volume Name'
    ,'挂载点': 'Mountpoint'
    ,'创建数据卷': 'Create Volume'
    ,'数据卷详情': 'Volume Details'
    ,'主机监控': 'Host Monitoring'
    ,'容器监控': 'Container Monitoring'
    ,'近 24 小时主机资源': 'Host Resources (24h)'
    ,'近 24 小时容器资源': 'Container Resources (24h)'
    ,'进程数': 'PIDs'
    ,'选择容器查看历史': 'Select container for history'
    ,'审计日志': 'Audit Logs'
    ,'系统日志': 'System Logs'
    ,'按模块筛选（container/image/compose）': 'Filter by module (container/image/compose)'
    ,'全部结果': 'All Results'
    ,'已接收': 'Accepted'
    ,'按操作 / 对象 / 错误搜索': 'Search operation / target / error'
    ,'关键词筛选': 'Keyword filter'
    ,'基本设置': 'Basic Settings'
    ,'系统信息': 'System Info'
    ,'健康检查': 'Health Checks'
    ,'备份恢复': 'Backup & Restore'
    ,'监控采样间隔（秒）': 'Sample Interval (seconds)'
    ,'监控历史保留（天）': 'Retention (days)'
    ,'系统日志级别': 'Log Level'
    ,'保存配置': 'Save Config'
    ,'检查项': 'Check'
    ,'说明': 'Message'
    ,'创建备份': 'Create Backup'
    ,'上传备份并恢复': 'Upload Backup & Restore'
    ,'备份文件': 'Backup File'
    ,'暂无备份': 'No backups'
    ,'按网络名称 / ID 搜索': 'Search by network name / ID'
    ,'网络详情': 'Network Details'
    ,'按数据卷名称搜索': 'Search by volume name'
    ,'网络 RX/TX': 'Network RX/TX'
    ,'时间': 'Time'
    ,'模块': 'Module'
    ,'对象': 'Target'
    ,'参数摘要': 'Params'
    ,'结果': 'Result'
    ,'耗时': 'Duration'
    ,'失败原因': 'Error'
    ,'暂无系统日志': 'No system logs'
    ,'版本': 'Version'
    ,'服务器时间': 'Server Time'
    ,'数据目录': 'Data Directory'
    ,'按项目名 / 描述搜索': 'Search by project name / description'
    ,'创建项目': 'Create Project'
    ,'导入项目': 'Import Project'
    ,'外部项目': 'External Projects'
    ,'项目名称': 'Project Name'
    ,'描述': 'Description'
    ,'服务数': 'Services'
    ,'来源': 'Source'
    ,'最后部署': 'Last Deployed'
    ,'更新时间': 'Updated At'
    ,'打开': 'Open'
    ,'创建 Compose 项目': 'Create Compose Project'
    ,'项目描述': 'Project Description'
    ,'Compose YAML': 'Compose YAML'
    ,'.env 文件': '.env File'
    ,'导入 Compose 项目': 'Import Compose Project'
    ,'Compose 文件': 'Compose File'
    ,'YAML 内容': 'YAML Content'
    ,'从目录导入': 'Import from Directory'
    ,'外部 Compose 项目': 'External Compose Projects'
    ,'工作目录': 'Working Directory'
    ,'暂无外部项目': 'No external projects'
    ,'保存': 'Save'
    ,'校验': 'Validate'
    ,'部署': 'Deploy'
    ,'版本历史': 'Version History'
    ,'查看 Diff': 'View Diff'
    ,'项目容器': 'Project Containers'
    ,'状态详情': 'Status Details'
    ,'.env 文件（可选）': '.env File (optional)'
    ,'Compose 配置校验': 'Compose Config Validation'
    ,'校验通过': 'Validation Passed'
    ,'校验失败': 'Validation Failed'
    ,'项目日志': 'Project Logs'
    ,'恢复版本': 'Restore Version'
    ,'删除 Compose 项目': 'Delete Compose Project'
    ,'Down': 'Down'
    ,'确认执行': 'Confirm'
    ,'确认删除': 'Delete'
    ,'版本 Diff': 'Version Diff'
    ,'env文件': '.env File'
    ,'env文件可选': '.env File (optional)'
  }
}
