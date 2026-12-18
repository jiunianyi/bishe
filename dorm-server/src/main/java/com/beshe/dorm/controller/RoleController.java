package com.beshe.dorm.controller;

import static com.beshe.dorm.common.Menu.*;
import com.beshe.dorm.annotation.RequireMenu;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.entity.SysRole;
import com.beshe.dorm.service.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/roles")
@RequireMenu(ROLES)
public class RoleController {

    @Autowired
    private RoleService roleService;

    @GetMapping
    public Result<List<SysRole>> list() {
        return Result.ok(roleService.list());
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        roleService.update(id, body);
        return Result.ok();
    }
}
