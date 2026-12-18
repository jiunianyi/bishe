package com.beshe.dorm.controller;

import static com.beshe.dorm.common.Menu.*;
import com.beshe.dorm.annotation.RequireMenu;
import com.beshe.dorm.common.MapUtil;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.service.RepairService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/repairs")
public class RepairController {

    @Autowired
    private RepairService repairService;

    @PostMapping
    @RequireMenu(MY_REPAIRS)
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        return Result.ok(repairService.create(body));
    }

    @GetMapping("/my")
    @RequireMenu(MY_REPAIRS)
    public Result<PageResult<Map<String, Object>>> my(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer status) {
        return Result.ok(repairService.my(pageNum, pageSize, status));
    }

    @GetMapping
    @RequireMenu({REPAIR_MANAGE, CLASS_REPAIRS})
    public Result<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String faultType,
            @RequestParam(required = false) String roomNo,
            @RequestParam(required = false) String orderNo) {
        return Result.ok(repairService.page(pageNum, pageSize, status, faultType, roomNo, orderNo));
    }

    @GetMapping("/worker")
    @RequireMenu(WORK_ORDERS)
    public Result<PageResult<Map<String, Object>>> worker(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer status) {
        return Result.ok(repairService.worker(pageNum, pageSize, status));
    }

    @GetMapping("/{id}")
    @RequireMenu({MY_REPAIRS, REPAIR_MANAGE, WORK_ORDERS, CLASS_REPAIRS})
    public Result<Map<String, Object>> detail(@PathVariable Integer id) {
        return Result.ok(repairService.detail(id));
    }

    @GetMapping("/{id}/image")
    @RequireMenu({MY_REPAIRS, REPAIR_MANAGE, WORK_ORDERS, CLASS_REPAIRS})
    public ResponseEntity<FileSystemResource> image(@PathVariable Integer id) {
        var file = new FileSystemResource(repairService.image(id));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaTypeFactory.getMediaType(file).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .body(file);
    }

    @PutMapping("/{id}/audit")
    @RequireMenu(REPAIR_MANAGE)
    public Result<Void> audit(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        repairService.audit(id, MapUtil.getBool(body, "pass"), MapUtil.getStr(body, "remark"));
        return Result.ok();
    }

    @PutMapping("/{id}/assign")
    @RequireMenu(REPAIR_MANAGE)
    public Result<Void> assign(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        repairService.assign(id, MapUtil.getInt(body, "repairUserId"));
        return Result.ok();
    }

    @PutMapping("/{id}/start")
    @RequireMenu(WORK_ORDERS)
    public Result<Void> start(@PathVariable Integer id) {
        repairService.start(id);
        return Result.ok();
    }

    @PutMapping("/{id}/finish")
    @RequireMenu(WORK_ORDERS)
    public Result<Void> finish(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        repairService.finish(id, MapUtil.getStr(body, "repairResult"), MapUtil.getStr(body, "material"));
        return Result.ok();
    }

    @PutMapping("/{id}/accept")
    @RequireMenu(MY_REPAIRS)
    public Result<Void> accept(@PathVariable Integer id) {
        repairService.accept(id);
        return Result.ok();
    }

    @GetMapping("/{id}/logs")
    @RequireMenu({MY_REPAIRS, REPAIR_MANAGE, WORK_ORDERS, CLASS_REPAIRS})
    public Result<List<Map<String, Object>>> logs(@PathVariable Integer id) {
        return Result.ok(repairService.logs(id));
    }
}
