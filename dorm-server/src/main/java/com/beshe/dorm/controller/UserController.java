package com.beshe.dorm.controller;

import static com.beshe.dorm.common.Menu.*;
import com.beshe.dorm.annotation.RequireMenu;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.service.UserService;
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
@RequestMapping("/api/users")
@RequireMenu(USERS)
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping
    public Result<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String realName,
            @RequestParam(required = false) Integer roleId,
            @RequestParam(required = false) String className,
            @RequestParam(required = false) Integer status) {
        return Result.ok(userService.page(pageNum, pageSize, username, realName, roleId, className, status));
    }

    @PostMapping
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        userService.create(body);
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        userService.update(id, body);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        userService.delete(id);
        return Result.ok();
    }

    @PutMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Integer id) {
        userService.resetPassword(id);
        return Result.ok();
    }

    @PutMapping("/reset-student-password/{studentId}")
    @RequireMenu(CLASS_STAY)
    public Result<Void> resetStudentPassword(@PathVariable Integer studentId) {
        userService.resetStudentPassword(studentId);
        return Result.ok();
    }

    @GetMapping("/repairmen")
    @RequireMenu(REPAIR_MANAGE)
    public Result<List<Map<String, Object>>> repairmen() {
        return Result.ok(userService.repairmen());
    }
}
