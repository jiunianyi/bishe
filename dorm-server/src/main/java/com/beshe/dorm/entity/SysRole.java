package com.beshe.dorm.entity;

import com.beshe.dorm.common.Menu;
import java.util.List;

public class SysRole {

    public List<String> getAssignableMenus() {
        return Menu.keys(Menu.assignable(roleId));
    }

    public List<String> getPermissions() {
        return Menu.keys(Menu.resolve(roleId, perms));
    }

    private Integer roleId;
    private String roleName;
    private String roleKey;
    private String perms;
    private String remark;

    public Integer getRoleId() {
        return roleId;
    }

    public void setRoleId(Integer roleId) {
        this.roleId = roleId;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    public String getRoleKey() {
        return roleKey;
    }

    public void setRoleKey(String roleKey) {
        this.roleKey = roleKey;
    }

    public String getPerms() {
        return perms;
    }

    public void setPerms(String perms) {
        this.perms = perms;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
