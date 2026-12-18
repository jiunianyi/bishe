package com.beshe.dorm.controller;

import static com.beshe.dorm.common.Menu.*;
import com.beshe.dorm.annotation.RequireMenu;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.service.StudentService;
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
@RequestMapping("/api/students")
@RequireMenu(STUDENTS)
public class StudentController {

    @Autowired
    private StudentService studentService;

    @GetMapping
    @RequireMenu({STUDENTS, CLASS_STAY})
    public Result<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) String className,
            @RequestParam(required = false) Integer buildingId,
            @RequestParam(required = false) Integer roomId,
            @RequestParam(required = false) Boolean onlyNoRoom) {
        return Result.ok(studentService.page(pageNum, pageSize, name, studentNo, className,
                buildingId, roomId, onlyNoRoom));
    }

    @GetMapping("/checkin-candidates")
    @RequireMenu(CHECK_IN)
    public Result<PageResult<Map<String, Object>>> checkinCandidates(
            @RequestParam(defaultValue = "1") int pageNum, @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(studentService.candidates(pageNum, pageSize, true));
    }

    @GetMapping("/checkout-candidates")
    @RequireMenu(CHECK_OUT)
    public Result<PageResult<Map<String, Object>>> checkoutCandidates(
            @RequestParam(defaultValue = "1") int pageNum, @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(studentService.candidates(pageNum, pageSize, false));
    }

    @GetMapping("/classes")
    @RequireMenu({STUDENTS, USERS})
    public Result<List<String>> classes() {
        return Result.ok(studentService.classes());
    }

    @PostMapping
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        studentService.create(body);
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        studentService.update(id, body);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @RequireMenu(value = STUDENTS, roles = 5)
    public Result<Void> delete(@PathVariable Integer id) {
        studentService.delete(id);
        return Result.ok();
    }

    @PostMapping("/{id}/open-account")
    public Result<Void> openAccount(@PathVariable Integer id) {
        studentService.openAccount(id);
        return Result.ok();
    }
}
