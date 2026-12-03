package com.dockerpilot.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dockerpilot.common.BusinessException;
import com.dockerpilot.common.ErrorCode;
import com.dockerpilot.common.PageResult;
import com.dockerpilot.task.entity.SysTask;
import com.dockerpilot.task.mapper.SysTaskMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;

@Service
public class TaskService {

    private static final Logger log = LoggerFactory.getLogger(TaskService.class);

    private final SysTaskMapper taskMapper;
    private final Executor taskExecutor;
    private final Map<Long, CopyOnWriteArrayList<SseEmitter>> listeners = new ConcurrentHashMap<>();
    private final Set<Long> cancelled = ConcurrentHashMap.newKeySet();

    public TaskService(SysTaskMapper taskMapper, @Qualifier("taskExecutor") Executor taskExecutor) {
        this.taskMapper = taskMapper;
        this.taskExecutor = taskExecutor;
    }

    public SysTask create(String type, String name, String params) {
        SysTask task = new SysTask();
        task.setTaskType(type);
        task.setTaskName(name);
        task.setStatus("PENDING");
        task.setParams(params);
        task.setProgress(0);
        task.setCreatedAt(now());
        taskMapper.insert(task);
        return task;
    }

    public void runAsync(Long taskId, TaskWork work) {
        taskExecutor.execute(() -> {
            SysTask task = taskMapper.selectById(taskId);
            if (task == null || !"PENDING".equals(task.getStatus())) {
                return;
            }
            task.setStatus("RUNNING");
            task.setStartedAt(now());
            task.setProgress(1);
            taskMapper.updateById(task);
            broadcast(task);
            TaskContext context = new TaskContext(taskId);
            try {
                work.run(context);
                if (cancelled.remove(taskId)) {
                    finish(taskId, "CANCELLED", null);
                } else {
                    finish(taskId, "SUCCESS", null);
                }
            } catch (CancellationException ex) {
                cancelled.remove(taskId);
                finish(taskId, "CANCELLED", null);
            } catch (Exception ex) {
                cancelled.remove(taskId);
                log.warn("Task {} failed", taskId, ex);
                finish(taskId, "FAILED", ex.getMessage());
            }
        });
    }

    public void updateProgress(Long taskId, Integer progress, String output) {
        SysTask task = taskMapper.selectById(taskId);
        if (task == null) {
            return;
        }
        if (progress != null) {
            task.setProgress(progress);
        }
        if (output != null) {
            task.setOutput(output);
        }
        taskMapper.updateById(task);
        broadcast(task);
    }

    public void setResult(Long taskId, String result) {
        SysTask task = taskMapper.selectById(taskId);
        if (task == null) {
            return;
        }
        task.setResult(result);
        taskMapper.updateById(task);
        broadcast(task);
    }

    private void finish(Long taskId, String status, String error) {
        SysTask task = taskMapper.selectById(taskId);
        if (task == null) {
            return;
        }
        task.setStatus(status);
        if ("SUCCESS".equals(status)) {
            task.setProgress(100);
        }
        task.setErrorMsg(error);
        task.setFinishedAt(now());
        taskMapper.updateById(task);
        broadcast(task);
        completeListeners(taskId);
    }

    public PageResult<SysTask> list(String status, int page, int pageSize) {
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 100);
        LambdaQueryWrapper<SysTask> countWrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            countWrapper.eq(SysTask::getStatus, status);
        }
        long total = taskMapper.selectCount(countWrapper);
        LambdaQueryWrapper<SysTask> listWrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            listWrapper.eq(SysTask::getStatus, status);
        }
        listWrapper.orderByDesc(SysTask::getCreatedAt);
        listWrapper.last("LIMIT " + safePageSize + " OFFSET " + ((safePage - 1) * safePageSize));
        List<SysTask> records = taskMapper.selectList(listWrapper);
        return new PageResult<>(records, total, safePage, safePageSize);
    }

    public SysTask get(Long id) {
        SysTask task = taskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "任务不存在");
        }
        return task;
    }

    public void cancel(Long id) {
        SysTask task = get(id);
        if ("PENDING".equals(task.getStatus())) {
            finish(id, "CANCELLED", null);
            cancelled.add(id);
        } else if ("RUNNING".equals(task.getStatus())) {
            cancelled.add(id);
        } else {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "任务已结束，无法取消");
        }
    }

    public SseEmitter subscribe(Long id) {
        SysTask task = get(id);
        SseEmitter emitter = new SseEmitter(0L);
        if (isTerminal(task.getStatus())) {
            try {
                emitter.send(SseEmitter.event().name("task").data(task));
                emitter.complete();
            } catch (Exception ignored) {
                // 客户端已断开
            }
            return emitter;
        }
        listeners.computeIfAbsent(id, key -> new CopyOnWriteArrayList<>()).add(emitter);
        emitter.onCompletion(() -> removeListener(id, emitter));
        emitter.onTimeout(() -> removeListener(id, emitter));
        emitter.onError(ex -> removeListener(id, emitter));
        try {
            emitter.send(SseEmitter.event().name("task").data(task));
        } catch (Exception ignored) {
            removeListener(id, emitter);
        }
        return emitter;
    }

    private void broadcast(SysTask task) {
        CopyOnWriteArrayList<SseEmitter> list = listeners.get(task.getId());
        if (list == null) {
            return;
        }
        for (SseEmitter emitter : list) {
            try {
                emitter.send(SseEmitter.event().name("task").data(task));
            } catch (Exception ex) {
                removeListener(task.getId(), emitter);
            }
        }
    }

    private void completeListeners(Long id) {
        CopyOnWriteArrayList<SseEmitter> list = listeners.remove(id);
        if (list == null) {
            return;
        }
        for (SseEmitter emitter : list) {
            try {
                emitter.complete();
            } catch (Exception ignored) {
                // 忽略
            }
        }
    }

    private void removeListener(Long id, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> list = listeners.get(id);
        if (list != null) {
            list.remove(emitter);
            if (list.isEmpty()) {
                listeners.remove(id);
            }
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    public void recoverInterruptedTasks() {
        LambdaUpdateWrapper<SysTask> wrapper = new LambdaUpdateWrapper<>();
        wrapper.in(SysTask::getStatus, List.of("PENDING", "RUNNING"))
                .set(SysTask::getStatus, "FAILED")
                .set(SysTask::getErrorMsg, "应用重启，任务中断")
                .set(SysTask::getFinishedAt, now());
        int count = taskMapper.update(null, wrapper);
        if (count > 0) {
            log.info("Marked {} interrupted task(s) as failed on startup", count);
        }
    }

    private boolean isTerminal(String status) {
        return "SUCCESS".equals(status) || "FAILED".equals(status) || "CANCELLED".equals(status);
    }

    private String now() {
        return LocalDateTime.now().toString();
    }

    public class TaskContext {

        private final Long taskId;

        private TaskContext(Long taskId) {
            this.taskId = taskId;
        }

        public void progress(int progress) {
            updateProgress(taskId, progress, null);
        }

        public void progress(int progress, String output) {
            updateProgress(taskId, progress, output);
        }

        public void setResult(String result) {
            TaskService.this.setResult(taskId, result);
        }

        public boolean isCancelled() {
            return cancelled.contains(taskId);
        }

        public void checkCancelled() {
            if (cancelled.contains(taskId)) {
                throw new CancellationException("任务已取消");
            }
        }
    }

    @FunctionalInterface
    public interface TaskWork {
        void run(TaskContext context) throws Exception;
    }
}
