package com.beshe.dorm.controller;

import static com.beshe.dorm.common.Menu.*;
import com.beshe.dorm.annotation.RequireMenu;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.service.HealthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/healths")
public class HealthController {

    @Autowired
    private HealthService healthService;

    @PostMapping
    @RequireMenu(HEALTH_CHECK)
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        healthService.create(body);
        return Result.ok();
    }

    @GetMapping
    @RequireMenu(HEALTH_LIST)
    public Result<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer buildingId,
            @RequestParam(required = false) Integer roomId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.ok(healthService.page(pageNum, pageSize, buildingId, roomId, startDate, endDate));
    }

    @GetMapping("/stats")
    @RequireMenu(value = HEALTH_LIST, roles = {2, 3, 5})
    public Result<Map<String, Object>> stats(
            @RequestParam(required = false) Integer buildingId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.ok(healthService.stats(buildingId, startDate, endDate));
    }
}
