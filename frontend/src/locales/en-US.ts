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
    failed: 'Refresh the page and check the current state before trying again.'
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
    required: 'Enter your username and password to sign in.'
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
    required: 'Enter your current and new passwords.',
    mismatch: 'Enter the same new password in both fields.',
    changed: 'Password changed. Sign in again.'
  },
  terminal: {
    closed: '[Connection closed]',
    error: 'Check that the container is running, then reopen the terminal.'
  },
  container: {
    selfLabel: 'DockerPilot instance',
    imageRequired: 'Enter an image to run, such as alpine:3.20.',
    created: 'Container created',
    stopConfirm: 'Stop container {name}?',
    deleteConfirm: 'Force delete container {name}? This cannot be undone.',
    actionSuccess: '{action} completed',
    nameRequired: 'Enter a new name for the container.',
    renamed: 'Container renamed',
    logsStarted: 'Log download started',
    logsFailed: 'Refresh the container list and download the logs again.',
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
    repositoryRequired: 'Enter a repository to pull from, such as library/alpine.',
    pulled: 'Image pulled',
    targetRequired: 'Enter a destination repository, such as registry.example.com/team/app.',
    pushed: 'Image pushed',
    tagged: 'Tag added',
    deleteConfirm: 'Delete image {name}? This cannot be undone.',
    dangerTitle: 'Confirm destructive action',
    deleted: 'Image deleted',
    importCreated: 'Import task created',
    buildRequired: 'Enter an image name and select a TAR build context containing the Dockerfile.',
    downloadStarted: 'Download started',
    downloadFailed: 'Check that the export succeeded in Tasks, then download the image again.',
    pullRepositoryPlaceholder: 'For example library/alpine',
    tagRepositoryPlaceholder: 'For example team/my-image',
    pushRepositoryPlaceholder: 'For example registry.example.com/team/app',
    buildTagPlaceholder: 'For example team/my-app:1.0.0',
    offlineBuildWarning: 'Offline builds do not pull base images. Make sure they are available locally.'
  },
  compose: {
    dirRequired: 'Enter the project name and its directory name under data/compose.',
    dirImported: 'Directory imported',
    fileRequired: 'Enter the project name and select a .yml or .yaml file.',
    imported: 'Project imported',
    nameRequired: 'Enter a name for the Compose project.',
    yamlRequired: 'Enter Compose YAML defining at least one service.',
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
    nameRequired: 'Enter a name for the new network.',
    created: 'Network created',
    deleteConfirm: 'Delete network {name}?',
    dangerTitle: 'Confirm destructive action',
    deleted: 'Network deleted',
    containerRequired: 'Select a container to connect to this network.',
    connected: 'Container connected',
    disconnectConfirm: 'Disconnect this container from the network?',
    operationTitle: 'Confirm action',
    disconnected: 'Container disconnected'
  },
  volume: {
    nameRequired: 'Enter a name for the new volume.',
    created: 'Volume created',
    deleteConfirm: 'Delete volume {name}? Its data cannot be recovered.',
    dangerTitle: 'Confirm destructive action',
    deleted: 'Volume deleted',
    inUse: 'The volume is in use by a container',
    forceDeleteTitle: 'Force delete',
    forceDeleteConfirm: 'The volume is in use. Force delete it?',
    forceDeleted: 'Volume force deleted',
    deleteFailed: 'Refresh the volume list and check which containers use this volume.'
  },
  monitor: {
    loadFailed: 'Check the Docker engine connection, then refresh monitoring.',
    cpuLegend: 'CPU %',
    memoryPercentLegend: 'Memory %',
    memoryMbLegend: 'Memory MB'
  },
  task: {
    downloadStarted: 'Download started',
    downloadFailed: 'Refresh Tasks and confirm the task succeeded before downloading its file.'
  },
  mirrors: {
    title: 'Registry Mirrors',
    running: 'Active configuration',
    refresh: 'Refresh active configuration',
    checkedAt: 'Last checked at {time}',
    unreachable: 'Check the target Docker engine connection, then refresh the active configuration.',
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
    duplicate: 'This address is already listed. Remove the duplicate entry.',
    invalid: 'Enter an HTTPS URL such as https://mirror.example.com. An optional port is allowed. Remove paths, credentials, queries and fragments.',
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
    downloadFailed: 'Refresh the backup list and confirm the file is available before downloading it again.',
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
    timeout: 'The command timed out. Check host load and run the check again.',
    checkTimeout: 'The check timed out. Refresh the health status.',
    checkUnavailable: 'The result is unavailable. Refresh the health status.',
    available: '{free} GB available / {total} GB total',
    taskBacklog: 'Pending or running tasks: {count}',
    tasksUnavailable: 'Open Tasks to check the queue status.',
    jwtValid: 'Length is valid',
    jwtTooShort: 'Configure a signing key with at least 32 characters.'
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
    projectCreateFile: 'Check write permissions and free space in the project directory.',
    projectSaveFile: 'Check directory permissions and free space before saving again.',
    projectDeleteFile: 'Check directory permissions and refresh the project status.',
    projectRestoreFile: 'Check that project files are readable and writable, then refresh the version history.',
    projectImportDir: 'Check the project files and their read permissions.',
    unknownSetting: 'Refresh Settings and save again using the available fields.',
    settingValue: 'Check the setting values and save again.',
    imageId: 'Select an image to tag.',
    timeout: 'The request timed out. Refresh the page to check the result before retrying.',
    currentPassword: 'Enter your current password again.',
    selfUnresolved: 'DockerPilot could not identify its own container. Check the deployment label and Docker connection.',
    selfContainer: 'This container runs DockerPilot. Select a different container.',
    selfProject: 'This project runs DockerPilot. Select a different project.',
    taskMissing: 'Refresh Tasks to see the available tasks.',
    taskEnded: 'The task has finished. Refresh Tasks to see its result.',
    logMissing: 'Check that DockerPilot has created a system log file.',
    projectTaken: 'Choose a different project name. This one is already in use.',
    directoryTaken: 'Choose an empty directory or a different project name.',
    composeFile: 'Check that the selected directory contains compose.yaml or docker-compose.yml.',
    versionMissing: 'Refresh the version history and select an available version.',
    projectMissing: 'Refresh the Compose project list to find an available project.',
    projectPath: 'Choose a subdirectory of the project storage directory.',
    projectName: 'Start with a lowercase letter or digit. Use only lowercase letters, digits, underscores and hyphens.',
    interrupted: 'The Compose command was interrupted. Refresh the project status before continuing.',
    interval: 'Enter a sampling interval between 3 and 300 seconds.',
    retention: 'Enter a retention period between 1 and 365 days.',
    emptyConfig: 'Enter at least one setting before saving.',
    backupMissing: 'Refresh the backup list and select an available file.',
    selectBackup: 'Select the DockerPilot backup to restore.',
    backupPath: 'This archive contains an unsafe path. Choose a trusted DockerPilot backup.',
    backupDatabase: 'The database file is missing. Select a complete DockerPilot backup.',
    selectImage: 'Select a Docker image TAR file to import.',
    invalidImage: 'Select an image TAR created by docker save or image export.',
    exportSelection: 'Select at least one image before exporting.',
    buildArchive: 'Select a TAR build context containing the Dockerfile.',
    buildTag: 'Enter an image name and tag, such as team/app:1.0.',
    exportPending: 'Check the export progress in Tasks and download the file after it succeeds.',
    exportMissing: 'Export the images again to create a new download.',
    portMapping: 'Enter the port mapping as hostPort:containerPort/protocol, such as 8080:80/tcp.',
    volumeUsed: 'Check the containers using this volume before deleting it.',
    composeStart: 'Check the Docker Compose installation on the target host.',
    composeTimeout: 'The Compose command timed out. Refresh the project status before continuing.',
    generic: 'Refresh the page to check the result. If the issue persists, check the system log.',
    network: 'Check your network connection and confirm DockerPilot is running.',
    downloadFailed: 'Refresh the system log and try downloading the file again.',
    logRequestFailed: 'Refresh the container list, confirm the container exists, then reopen its logs.',
    '400': 'Check the entered values and file format before submitting again.',
    '401': 'Sign in to DockerPilot again to continue.',
    '403': 'Contact your administrator to check your permissions for this action.',
    '404': 'Refresh the list and select an available resource.',
    '409': 'Refresh the list and check the current resource state.',
    '500': 'DockerPilot could not complete the request. Check the system log for details.',
    '1001': 'Check your username and password, then sign in again.',
    '1002': 'Too many sign-in attempts. Wait for the account lock to expire before signing in again.',
    '2001': 'Docker could not complete the action. Check the engine connection and resource state.'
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
    ,'近 30 分钟主机资源': 'Host Resources (30 min)'
    ,'近 30 分钟容器资源': 'Container Resources (30 min)'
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
