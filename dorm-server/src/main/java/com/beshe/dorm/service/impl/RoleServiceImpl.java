package com.beshe.dorm.service.impl;

import com.beshe.dorm.common.Menu;
import com.beshe.dorm.common.MapUtil;
import com.beshe.dorm.entity.SysRole;
import com.beshe.dorm.exception.BizException;
import com.beshe.dorm.mapper.SysRoleMapper;
import com.beshe.dorm.service.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class RoleServiceImpl implements RoleService {

    @Autowired
    private SysRoleMapper sysRoleMapper;

    @Override
    public List<SysRole> list() {
        return sysRoleMapper.selectAll();
    }

    @Override
    public void update(Integer id, Map<String, Object> body) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            throw new BizException("角色不存在");
        }
        String roleName = MapUtil.getStr(body, "roleName");
        if (roleName == null) {
            throw new BizException(400, "角色名称不能为空");
        }
        role.setRoleName(roleName);
        if (body.containsKey("perms")) {
            if (!(body.get("perms") instanceof String perms)) {
                throw new BizException(400, "菜单权限格式无效");
            }
            role.setPerms(Menu.validate(id, perms.trim()));
        }
        role.setRemark(MapUtil.getStr(body, "remark") == null ? "" : MapUtil.getStr(body, "remark"));
        sysRoleMapper.update(role);
    }
}
