package com.beshe.dorm.common;

import com.beshe.dorm.exception.BizException;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** 角色决定可分配范围，实际授权仅来自 sys_role.perms 中的叶子键。 */
public enum Menu {
    DASHBOARD("dashboard", 2, 3, 4, 5),
    USERS("system:user", 5),
    ROLES("system:role", 5),
    BUILDINGS("dorm:building", 2, 5),
    ROOMS("dorm:room", 2, 5),
    STUDENTS("dorm:student", 2, 5),
    MY_STAY("stay:my", 1),
    TRANSFER("stay:apply", 1),
    CHECK_IN("stay:checkin", 2, 5),
    CHECK_OUT("stay:checkout", 2, 5),
    STAY_AUDIT("stay:audit", 2, 5),
    CLASS_STAY("stay:class", 3),
    MY_REPAIRS("repair:my", 1),
    REPAIR_MANAGE("repair:manage", 2, 5),
    WORK_ORDERS("repair:worker", 4),
    CLASS_REPAIRS("repair:list", 3),
    HEALTH_CHECK("health:check", 2, 5),
    HEALTH_LIST("health:list", 1, 2, 3, 5),
    NOTICES("notice:list", 1, 2, 3, 4, 5),
    PUBLISH("notice:publish", 1, 2, 3, 4, 5),
    STATS("stats", 2, 3, 5);

    private final String key;
    private final Set<Integer> roles;

    Menu(String key, Integer... roles) {
        this.key = key;
        this.roles = Set.of(roles);
    }

    public static List<String> keys(Set<Menu> menus) {
        return menus.stream().map(menu -> menu.key).toList();
    }

    public static Set<Menu> assignable(Integer roleId) {
        EnumSet<Menu> menus = EnumSet.noneOf(Menu.class);
        for (Menu menu : values()) {
            if (roleId != null && menu.roles.contains(roleId)) menus.add(menu);
        }
        return menus;
    }

    public static Set<Menu> resolve(Integer roleId, String perms) {
        Set<Menu> menus = assignable(roleId);
        List<String> saved = Arrays.stream(perms == null ? new String[0] : perms.split(","))
                .map(String::trim).toList();
        // 兼容旧版管理员 ALL。父节点、未知键和不适用的旧权限均不授权。
        if (!Integer.valueOf(5).equals(roleId) || !saved.contains("ALL")) {
            menus.removeIf(menu -> !saved.contains(menu.key));
        }
        return menus;
    }

    public static String validate(int roleId, String perms) {
        Set<Menu> menus = resolve(roleId, perms);
        List<String> keys = keys(menus);
        if (perms != null && !(roleId == 5 && "ALL".equals(perms))) {
            for (String key : perms.split(",")) {
                if (!key.isBlank() && !keys.contains(key.trim())) {
                    throw new BizException(400, "该角色不可分配此菜单：" + key.trim());
                }
            }
        }
        if (roleId == 5 && !menus.contains(ROLES)) {
            throw new BizException(400, "管理员必须保留角色管理权限，以便继续分配菜单");
        }
        return String.join(",", keys);
    }
}
