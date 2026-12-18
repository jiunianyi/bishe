package com.beshe.dorm.controller;

import static com.beshe.dorm.common.Menu.*;
import com.beshe.dorm.annotation.RequireMenu;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.service.NoticeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/notices")
@RequireMenu(NOTICES)
public class NoticeController {

    @Autowired
    private NoticeService noticeService;

    @GetMapping
    public Result<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer excludeId) {
        return Result.ok(noticeService.page(pageNum, pageSize, keyword, excludeId));
    }

    @GetMapping("/published")
    @RequireMenu(PUBLISH)
    public Result<PageResult<Map<String, Object>>> published(
            @RequestParam(defaultValue = "1") int pageNum, @RequestParam(defaultValue = "10") int pageSize) {
        return Result.ok(noticeService.published(pageNum, pageSize));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Integer id) {
        return Result.ok(noticeService.detail(id));
    }

    @PostMapping
    @RequireMenu(PUBLISH)
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        noticeService.create(body);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @RequireMenu(PUBLISH)
    public Result<Void> delete(@PathVariable Integer id) {
        noticeService.delete(id);
        return Result.ok();
    }
}
