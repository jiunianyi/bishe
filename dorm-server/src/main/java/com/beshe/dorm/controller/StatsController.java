package com.beshe.dorm.controller;

import static com.beshe.dorm.common.Menu.*;
import com.beshe.dorm.annotation.RequireMenu;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.service.StatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stats")
@RequireMenu(STATS)
public class StatsController {

    @Autowired
    private StatsService statsService;

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(statsService.overview());
    }

    @GetMapping("/occupancy")
    public Result<List<Map<String, Object>>> occupancy() {
        return Result.ok(statsService.occupancy());
    }

    @GetMapping("/class-distribution")
    public Result<List<Map<String, Object>>> classDistribution() {
        return Result.ok(statsService.classDistribution());
    }

    @GetMapping("/repair-type")
    public Result<List<Map<String, Object>>> repairType() {
        return Result.ok(statsService.repairType());
    }

    @GetMapping("/repair-status")
    public Result<List<Map<String, Object>>> repairStatus() {
        return Result.ok(statsService.repairStatus());
    }

    @GetMapping("/repair-efficiency")
    public Result<Map<String, Object>> repairEfficiency() {
        return Result.ok(statsService.repairEfficiency());
    }

    @GetMapping("/health-trend")
    public Result<List<Map<String, Object>>> healthTrend() {
        return Result.ok(statsService.healthTrend());
    }
}
