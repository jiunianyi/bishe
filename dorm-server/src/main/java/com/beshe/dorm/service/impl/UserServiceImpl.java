package com.beshe.dorm.service.impl;

import com.beshe.dorm.common.Dicts;
import com.beshe.dorm.common.MapUtil;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.entity.StudentInfo;
import com.beshe.dorm.entity.SysUser;
import com.beshe.dorm.exception.BizException;
import com.beshe.dorm.mapper.DormBuildingMapper;
import com.beshe.dorm.mapper.StudentInfoMapper;
import com.beshe.dorm.mapper.SysUserMapper;
import com.beshe.dorm.service.UserService;
import com.beshe.dorm.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private DormBuildingMapper dormBuildingMapper;

    @Autowired
    private StudentInfoMapper studentInfoMapper;

    @Override
    public PageResult<Map<String, Object>> page(int pageNum, int pageSize, String username, String realName,
                                                Integer roleId, String className, Integer status) {
        Map<String, Object> params = new HashMap<>();
        params.put("username", username);
        params.put("realName", realName);
        params.put("roleId", roleId);
        params.put("className", className);
        params.put("status", status);
        params.put("offset", (pageNum - 1) * pageSize);
        params.put("size", pageSize);
        List<Map<String, Object>> list = sysUserMapper.selectPage(params);
        long total = sysUserMapper.countPage(params);
        return new PageResult<>(list, total);
    }

    @Override
    public void create(Map<String, Object> body) {
        String username = MapUtil.getStr(body, "username");
        String password = MapUtil.getStr(body, "password");
        String realName = MapUtil.getStr(body, "realName");
        Integer roleId = MapUtil.getInt(body, "roleId");
        if (username == null) {
            throw new BizException(400, "用户名不能为空");
        }
        if (password == null) {
            throw new BizException(400, "密码不能为空");
        }
        if (realName == null) {
            throw new BizException(400, "姓名不能为空");
        }
        if (!Dicts.validRoleId(roleId)) {
            throw new BizException(400, "角色不合法");
        }
        if (sysUserMapper.selectByUsername(username) != null) {
            throw new BizException("用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(DigestUtils.md5DigestAsHex(password.getBytes(StandardCharsets.UTF_8)));
        user.setRealName(realName);
        user.setRoleId(roleId);
        user.setPhone(MapUtil.getStr(body, "phone") == null ? "" : MapUtil.getStr(body, "phone"));
        user.setClassScope(roleId == 3 ? (MapUtil.getStr(body, "classScope") == null ? "" : MapUtil.getStr(body, "classScope")) : "");
        user.setBuildingId(roleId == 2 ? resolveBuildingId(body) : null);
        Integer status = MapUtil.getInt(body, "status");
        user.setStatus(status == null ? 1 : status);
        sysUserMapper.insert(user);
    }

    @Override
    public void update(Integer id, Map<String, Object> body) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        String realName = MapUtil.getStr(body, "realName");
        Integer roleId = MapUtil.getInt(body, "roleId");
        if (realName == null) {
            throw new BizException(400, "姓名不能为空");
        }
        if (!Dicts.validRoleId(roleId)) {
            throw new BizException(400, "角色不合法");
        }
        user.setRealName(realName);
        user.setRoleId(roleId);
        user.setPhone(MapUtil.getStr(body, "phone") == null ? "" : MapUtil.getStr(body, "phone"));
        user.setClassScope(roleId == 3 ? (MapUtil.getStr(body, "classScope") == null ? "" : MapUtil.getStr(body, "classScope")) : "");
        user.setBuildingId(roleId == 2 ? resolveBuildingId(body) : null);
        Integer status = MapUtil.getInt(body, "status");
        if (status != null) {
            user.setStatus(status);
        }
        sysUserMapper.update(user);
    }

    @Override
    public void delete(Integer id) {
        if (UserContext.userId().equals(id)) {
            throw new BizException("不能删除当前登录用户");
        }
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        if (sysUserMapper.countBusinessRefs(id) > 0) {
            throw new BizException("该用户存在业务数据，无法删除");
        }
        sysUserMapper.deleteById(id);
    }

    @Override
    public void resetPassword(Integer id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        sysUserMapper.updatePassword(id,
                DigestUtils.md5DigestAsHex("123456".getBytes(StandardCharsets.UTF_8)));
    }

    @Override
    public void resetStudentPassword(Integer studentId) {
        StudentInfo student = studentInfoMapper.selectById(studentId);
        if (student == null) {
            throw new BizException("学生不存在");
        }
        List<String> classes = UserContext.counselorClasses();
        if (classes == null || !classes.contains(student.getClassName())) {
            throw new BizException(403, "无权重置该班级学生密码");
        }
        if (student.getUserId() == null) {
            throw new BizException("该学生未开通账号");
        }
        sysUserMapper.updatePassword(student.getUserId(),
                DigestUtils.md5DigestAsHex("123456".getBytes(StandardCharsets.UTF_8)));
    }

    @Override
    public List<Map<String, Object>> repairmen() {
        return sysUserMapper.selectRepairmen();
    }

    private Integer resolveBuildingId(Map<String, Object> body) {
        Integer buildingId = MapUtil.getInt(body, "buildingId");
        if (buildingId == null || dormBuildingMapper.selectById(buildingId) == null) {
            throw new BizException(400, "请选择宿管负责的楼栋");
        }
        return buildingId;
    }
}
