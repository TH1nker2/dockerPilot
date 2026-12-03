package com.dockerpilot.system;

import com.dockerpilot.common.ApiResponse;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/logs/system")
public class SystemLogController {

    private final SystemLogService logService;

    public SystemLogController(SystemLogService logService) {
        this.logService = logService;
    }

    @GetMapping
    public ApiResponse<String> tail(@RequestParam(defaultValue = "200") int lines,
                                    @RequestParam(required = false) String keyword) throws Exception {
        return ApiResponse.ok(logService.tail(lines, keyword));
    }

    @GetMapping("/download")
    public ResponseEntity<Resource> download() {
        return logService.download();
    }
}
