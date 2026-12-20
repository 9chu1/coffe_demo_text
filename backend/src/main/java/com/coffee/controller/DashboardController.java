package com.coffee.controller;

import com.coffee.common.Result;
import com.coffee.security.RequiresRole;
import com.coffee.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RequiresRole("ADMIN")
@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public Result<Map<String, Object>> dashboard(@RequestParam(required = false) String date) {
        return Result.success(dashboardService.dashboard(date));
    }
}
