package com.beshe.dorm.controller;

import static com.beshe.dorm.common.Menu.*;
import com.beshe.dorm.annotation.RequireMenu;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.service.RoomService;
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
@RequestMapping("/api/rooms")
@RequireMenu(ROOMS)
public class RoomController {

    @Autowired
    private RoomService roomService;

    @GetMapping
    public Result<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer buildingId,
            @RequestParam(required = false) String roomNo,
            @RequestParam(required = false) Integer floor) {
        return Result.ok(roomService.page(pageNum, pageSize, buildingId, roomNo, floor));
    }

    @GetMapping("/all")
    @RequireMenu(value = {ROOMS, CHECK_IN, HEALTH_CHECK, HEALTH_LIST}, roles = {2, 3, 5})
    public Result<List<Map<String, Object>>> all(
            @RequestParam(required = false) Integer buildingId) {
        return Result.ok(roomService.all(buildingId));
    }

    @GetMapping("/available")
    @RequireMenu(TRANSFER)
    public Result<List<Map<String, Object>>> available() {
        return Result.ok(roomService.all(null).stream()
                .filter(room -> ((Number) room.get("usedBeds")).intValue() < ((Number) room.get("bedCount")).intValue())
                .toList());
    }

    @PostMapping
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        roomService.create(body);
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        roomService.update(id, body);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        roomService.delete(id);
        return Result.ok();
    }
}
