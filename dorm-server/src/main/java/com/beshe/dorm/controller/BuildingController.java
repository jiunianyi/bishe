package com.beshe.dorm.controller;

import static com.beshe.dorm.common.Menu.*;
import com.beshe.dorm.annotation.RequireMenu;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.service.BuildingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/buildings")
@RequireMenu(BUILDINGS)
public class BuildingController {

    @Autowired
    private BuildingService buildingService;

    @GetMapping
    public Result<List<Map<String, Object>>> list(
            @RequestParam(required = false) String buildingName) {
        return Result.ok(buildingService.list(buildingName));
    }

    @GetMapping("/options")
    @RequireMenu({ROOMS, USERS})
    public Result<List<Map<String, Object>>> options() {
        List<Map<String, Object>> options = buildingService.list(null).stream()
                .map(row -> Map.of("buildingId", row.get("buildingId"), "buildingName", row.get("buildingName")))
                .toList();
        return Result.ok(options);
    }

    @PostMapping
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        buildingService.create(body);
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        buildingService.update(id, body);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        buildingService.delete(id);
        return Result.ok();
    }
}
