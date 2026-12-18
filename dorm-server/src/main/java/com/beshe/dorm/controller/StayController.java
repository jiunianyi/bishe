package com.beshe.dorm.controller;

import static com.beshe.dorm.common.Menu.*;
import com.beshe.dorm.annotation.RequireMenu;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.service.StayService;
import org.springframework.beans.factory.annotation.Autowired;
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
@RequestMapping("/api/stay")
public class StayController {

    @Autowired
    private StayService stayService;

    @GetMapping("/my")
    @RequireMenu({MY_STAY, CLASS_STAY, STUDENTS})
    public Result<Map<String, Object>> my(@RequestParam(required = false) Integer studentId) {
        return Result.ok(stayService.my(studentId));
    }

    @GetMapping("/repair-room")
    @RequireMenu(MY_REPAIRS)
    public Result<Object> repairRoom() {
        return Result.ok(stayService.my(null).get("room"));
    }

    @GetMapping("/my-applies")
    @RequireMenu({MY_STAY, TRANSFER})
    public Result<List<Map<String, Object>>> myApplies() {
        return Result.ok(stayService.myApplies());
    }

    @PostMapping("/apply")
    @RequireMenu({MY_STAY, TRANSFER})
    public Result<Void> apply(@RequestBody Map<String, Object> body) {
        stayService.apply(body);
        return Result.ok();
    }

    @GetMapping("/applies")
    @RequireMenu(STAY_AUDIT)
    public Result<PageResult<Map<String, Object>>> applies(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Integer status) {
        return Result.ok(stayService.applies(pageNum, pageSize, type, status));
    }

    @PutMapping("/applies/{id}/audit")
    @RequireMenu(STAY_AUDIT)
    public Result<Void> audit(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        stayService.audit(id, body);
        return Result.ok();
    }

    @PostMapping("/checkin")
    @RequireMenu(CHECK_IN)
    public Result<Void> checkin(@RequestBody Map<String, Object> body) {
        stayService.checkin(body);
        return Result.ok();
    }

    @PutMapping("/bed")
    @RequireMenu(CHECK_IN)
    public Result<Void> changeBed(@RequestBody Map<String, Object> body) {
        stayService.changeBed(body);
        return Result.ok();
    }

    @PostMapping("/checkout")
    @RequireMenu(CHECK_OUT)
    public Result<Void> checkout(@RequestBody Map<String, Object> body) {
        stayService.checkout(body);
        return Result.ok();
    }
}
