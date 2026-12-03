package com.dockerpilot.audit;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dockerpilot.audit.entity.OperationLog;
import com.dockerpilot.audit.mapper.OperationLogMapper;
import com.dockerpilot.common.PageResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final OperationLogMapper logMapper;

    public AuditService(OperationLogMapper logMapper) {
        this.logMapper = logMapper;
    }

    public void record(String module, String operation, String target, String paramsSummary,
                       String result, String errorMsg, long durationMs) {
        try {
            OperationLog entry = new OperationLog();
            entry.setModule(module);
            entry.setOperation(operation);
            entry.setTarget(truncate(target, 300));
            entry.setParamsSummary(truncate(paramsSummary, 500));
            entry.setResult(result);
            entry.setErrorMsg(truncate(errorMsg, 1000));
            entry.setDurationMs(durationMs);
            entry.setCreatedAt(LocalDateTime.now().toString());
            logMapper.insert(entry);
        } catch (Exception ex) {
            // 审计失败不能影响业务操作
            log.warn("Failed to write audit log: {}", ex.getMessage());
        }
    }

    public void auditVoid(String module, String operation, String target, String params, Runnable action) {
        long start = System.currentTimeMillis();
        try {
            action.run();
            record(module, operation, target, params, "SUCCESS", null, System.currentTimeMillis() - start);
        } catch (RuntimeException ex) {
            record(module, operation, target, params, "FAILED", ex.getMessage(), System.currentTimeMillis() - start);
            throw ex;
        }
    }

    public <T> T audit(String module, String operation, String target, String params, Supplier<T> action) {
        long start = System.currentTimeMillis();
        try {
            T result = action.get();
            record(module, operation, target, params, "SUCCESS", null, System.currentTimeMillis() - start);
            return result;
        } catch (RuntimeException ex) {
            record(module, operation, target, params, "FAILED", ex.getMessage(), System.currentTimeMillis() - start);
            throw ex;
        }
    }

    public PageResult<OperationLog> list(String module, String result, String keyword, int page, int pageSize) {
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 200);
        LambdaQueryWrapper<OperationLog> countWrapper = new LambdaQueryWrapper<>();
        if (module != null && !module.isBlank()) {
            countWrapper.like(OperationLog::getModule, module);
        }
        if (result != null && !result.isBlank()) {
            countWrapper.eq(OperationLog::getResult, result);
        }
        if (keyword != null && !keyword.isBlank()) {
            countWrapper.and(w -> w.like(OperationLog::getModule, keyword)
                    .or().like(OperationLog::getOperation, keyword)
                    .or().like(OperationLog::getTarget, keyword)
                    .or().like(OperationLog::getErrorMsg, keyword));
        }
        long total = logMapper.selectCount(countWrapper);
        LambdaQueryWrapper<OperationLog> listWrapper = new LambdaQueryWrapper<>();
        if (module != null && !module.isBlank()) {
            listWrapper.like(OperationLog::getModule, module);
        }
        if (result != null && !result.isBlank()) {
            listWrapper.eq(OperationLog::getResult, result);
        }
        if (keyword != null && !keyword.isBlank()) {
            listWrapper.and(w -> w.like(OperationLog::getModule, keyword)
                    .or().like(OperationLog::getOperation, keyword)
                    .or().like(OperationLog::getTarget, keyword)
                    .or().like(OperationLog::getErrorMsg, keyword));
        }
        listWrapper.orderByDesc(OperationLog::getCreatedAt);
        listWrapper.last("LIMIT " + safePageSize + " OFFSET " + ((safePage - 1) * safePageSize));
        List<OperationLog> items = logMapper.selectList(listWrapper);
        return new PageResult<>(items, total, safePage, safePageSize);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
