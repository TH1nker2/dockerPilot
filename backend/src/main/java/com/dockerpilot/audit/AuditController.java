package com.dockerpilot.audit;

import com.dockerpilot.audit.entity.OperationLog;
import com.dockerpilot.common.ApiResponse;
import com.dockerpilot.common.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit/logs")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<PageResult<OperationLog>> list(@RequestParam(required = false) String module,
                                                      @RequestParam(required = false) String result,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(auditService.list(module, result, keyword, page, pageSize));
    }
}
