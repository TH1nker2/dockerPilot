package com.dockerpilot.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaForwardController {

    @GetMapping({
            "/login",
            "/dashboard",
            "/containers",
            "/images",
            "/compose",
            "/compose/{id}",
            "/networks",
            "/volumes",
            "/monitor",
            "/tasks",
            "/logs",
            "/settings"
    })
    public String forward() {
        return "forward:/index.html";
    }
}
