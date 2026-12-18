package com.beshe.dorm.util;

import com.beshe.dorm.common.Menu;
import com.beshe.dorm.exception.BizException;

import java.util.Set;
import java.util.ArrayList;
import java.util.List;

public final class UserContext {

    private UserContext() {
    }

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static boolean has(Menu menu) {
        return get() != null && get().getMenus().contains(menu);
    }

    public static void require(Menu menu) {
        if (!has(menu)) throw new BizException(403, "无权限使用该功能");
    }

    public static Integer userId() {
        LoginUser u = get();
        return u == null ? null : u.getUserId();
    }

    /**
     * 当前用户为宿管(roleId=2)时返回其负责的楼栋ID，否则返回 null。
     */
    public static Integer dormBuildingId() {
        LoginUser u = get();
        if (u == null || u.getRoleId() == null || u.getRoleId() != 2) {
            return null;
        }
        return u.getBuildingId();
    }

    public static void clear() {
        HOLDER.remove();
    }

    /**
     * 当前用户为辅导员时返回其管辖班级列表（class_scope 按逗号拆分），否则返回 null。
     * class_scope 为空的辅导员返回空列表（表示看不到任何班级数据）。
     */
    public static List<String> counselorClasses() {
        LoginUser u = get();
        if (u == null || u.getRoleId() == null || u.getRoleId() != 3) {
            return null;
        }
        List<String> list = new ArrayList<>();
        String scope = u.getClassScope();
        if (scope != null && !scope.trim().isEmpty()) {
            for (String c : scope.split(",")) {
                String t = c.trim();
                if (!t.isEmpty()) {
                    list.add(t);
                }
            }
        }
        return list;
    }

    public static class LoginUser {

        private Set<Menu> menus = Set.of();

        public Set<Menu> getMenus() { return menus; }
        public void setMenus(Set<Menu> menus) { this.menus = menus; }

        private Integer userId;
        private String username;
        private String realName;
        private Integer roleId;
        private String roleName;
        private String phone;
        private String classScope;
        private Integer buildingId;

        public Integer getUserId() {
            return userId;
        }

        public void setUserId(Integer userId) {
            this.userId = userId;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getRealName() {
            return realName;
        }

        public void setRealName(String realName) {
            this.realName = realName;
        }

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

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getClassScope() {
            return classScope;
        }

        public void setClassScope(String classScope) {
            this.classScope = classScope;
        }

        public Integer getBuildingId() {
            return buildingId;
        }

        public void setBuildingId(Integer buildingId) {
            this.buildingId = buildingId;
        }
    }
}
