package com.beshe.dorm.controller;

import com.beshe.dorm.common.Result;
import com.beshe.dorm.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, Object> body) {
        return Result.ok(authService.login(
                body.get("username") == null ? null : String.valueOf(body.get("username")),
                body.get("password") == null ? null : String.valueOf(body.get("password"))));
    }

    @GetMapping("/info")
    public Result<Map<String, Object>> info() {
        return Result.ok(authService.info());
    }

    @PutMapping("/password")
    public Result<Void> password(@RequestBody Map<String, Object> body) {
        authService.changePassword(
                body.get("oldPassword") == null ? null : String.valueOf(body.get("oldPassword")),
                body.get("newPassword") == null ? null : String.valueOf(body.get("newPassword")));
        return Result.ok();
    }
}
