package com.dockerpilot.monitor;

import com.dockerpilot.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/monitor")
public class MonitorController {

    private final MonitorService monitorService;

    public MonitorController(MonitorService monitorService) {
        this.monitorService = monitorService;
    }

    @GetMapping("/host")
    public ApiResponse<MonitorService.HostView> host() {
        return ApiResponse.ok(monitorService.currentHost());
    }

    @GetMapping("/host/history")
    public ApiResponse<List<HostMetric>> hostHistory(@RequestParam(defaultValue = "24") int hours,
            @RequestParam(required = false) Integer minutes) {
        return ApiResponse.ok(monitorService.hostHistory(historyMinutes(hours, minutes)));
    }

    @GetMapping("/containers")
    public ApiResponse<List<MonitorService.ContainerView>> containers() {
        return ApiResponse.ok(monitorService.currentContainers());
    }

    @GetMapping("/containers/{id}/history")
    public ApiResponse<List<ContainerMetric>> containerHistory(@PathVariable String id,
                                                               @RequestParam(defaultValue = "24") int hours,
            @RequestParam(required = false) Integer minutes) {
        return ApiResponse.ok(monitorService.containerHistory(id, historyMinutes(hours, minutes)));
    }

    private int historyMinutes(int hours, Integer minutes) {
        return minutes == null ? Math.max(1, Math.min(hours, 168)) * 60 : minutes;
    }
}
