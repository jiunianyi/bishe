package com.beshe.dorm.service.impl;

import com.beshe.dorm.common.Menu;
import com.beshe.dorm.entity.SysRole;
import com.beshe.dorm.entity.SysUser;
import com.beshe.dorm.exception.BizException;
import com.beshe.dorm.mapper.SysRoleMapper;
import com.beshe.dorm.mapper.SysUserMapper;
import com.beshe.dorm.service.AuthService;
import com.beshe.dorm.util.JwtUtil;
import com.beshe.dorm.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private SysRoleMapper sysRoleMapper;

    @Override
    public Map<String, Object> login(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new BizException(400, "用户名和密码不能为空");
        }
        SysUser user = sysUserMapper.selectByUsername(username.trim());
        if (user == null) {
            throw new BizException("账号不存在");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException("账号已被禁用");
        }
        String md5 = DigestUtils.md5DigestAsHex(password.getBytes(StandardCharsets.UTF_8));
        if (!md5.equalsIgnoreCase(user.getPassword())) {
            throw new BizException("密码错误");
        }
        SysRole role = sysRoleMapper.selectById(user.getRoleId());
        if (role == null || (user.getRoleId() == 2 && user.getBuildingId() == null)) {
            throw new BizException("角色或负责楼栋未配置，请联系管理员");
        }
        String token = jwtUtil.generateToken(user.getUserId(), user.getRoleId(), user.getUsername(),
                user.getBuildingId());

        Map<String, Object> userMap = new LinkedHashMap<>();
        userMap.put("userId", user.getUserId());
        userMap.put("username", user.getUsername());
        userMap.put("realName", user.getRealName());
        userMap.put("roleId", user.getRoleId());
        userMap.put("roleName", role.getRoleName());
        userMap.put("permissions", Menu.keys(Menu.resolve(user.getRoleId(), role.getPerms())));
        userMap.put("buildingId", user.getBuildingId());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("user", userMap);
        return data;
    }

    @Override
    public Map<String, Object> info() {
        UserContext.LoginUser u = UserContext.get();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("userId", u.getUserId());
        map.put("username", u.getUsername());
        map.put("realName", u.getRealName());
        map.put("roleId", u.getRoleId());
        map.put("roleName", u.getRoleName());
        map.put("permissions", Menu.keys(u.getMenus()));
        map.put("phone", u.getPhone());
        map.put("classScope", u.getClassScope());
        map.put("buildingId", u.getBuildingId());
        return map;
    }

    @Override
    public void changePassword(String oldPassword, String newPassword) {
        if (newPassword == null || newPassword.trim().isEmpty()) {
            throw new BizException(400, "新密码不能为空");
        }
        Integer userId = UserContext.userId();
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        String oldMd5 = DigestUtils.md5DigestAsHex(
                (oldPassword == null ? "" : oldPassword).getBytes(StandardCharsets.UTF_8));
        if (!oldMd5.equalsIgnoreCase(user.getPassword())) {
            throw new BizException("原密码错误");
        }
        String newMd5 = DigestUtils.md5DigestAsHex(newPassword.getBytes(StandardCharsets.UTF_8));
        sysUserMapper.updatePassword(userId, newMd5);
    }
}
