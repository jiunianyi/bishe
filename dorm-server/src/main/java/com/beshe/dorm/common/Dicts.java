package com.beshe.dorm.common;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Dicts {

    private Dicts() {
    }

    public static final List<String> FAULT_TYPES =
            Arrays.asList("水电故障", "门窗故障", "家具设施", "网络故障", "其他");

    public static final List<String> NOTICE_TARGETS =
            Arrays.asList("ALL", "1", "2", "3", "4", "5");

    private static final Map<Integer, String> REPAIR_STATUS = new LinkedHashMap<>();
    private static final Map<Integer, String> APPLY_TYPE = new LinkedHashMap<>();
    private static final Map<Integer, String> APPLY_STATUS = new LinkedHashMap<>();
    private static final Map<String, String> NOTICE_TARGET = new LinkedHashMap<>();

    static {
        REPAIR_STATUS.put(0, "待审核");
        REPAIR_STATUS.put(1, "待派单");
        REPAIR_STATUS.put(2, "维修中");
        REPAIR_STATUS.put(3, "待验收");
        REPAIR_STATUS.put(4, "已完成");
        REPAIR_STATUS.put(5, "已驳回");

        APPLY_TYPE.put(1, "调宿");
        APPLY_TYPE.put(2, "退宿");

        APPLY_STATUS.put(0, "待审核");
        APPLY_STATUS.put(1, "通过");
        APPLY_STATUS.put(2, "驳回");

        NOTICE_TARGET.put("ALL", "全部");
        NOTICE_TARGET.put("1", "学生");
        NOTICE_TARGET.put("2", "宿管");
        NOTICE_TARGET.put("3", "辅导员");
        NOTICE_TARGET.put("4", "维修人员");
        NOTICE_TARGET.put("5", "管理员");
    }

    public static String repairStatusText(Integer status) {
        return status == null ? "" : REPAIR_STATUS.getOrDefault(status, "未知");
    }

    public static String applyTypeText(Integer type) {
        return type == null ? "" : APPLY_TYPE.getOrDefault(type, "未知");
    }

    public static String applyStatusText(Integer status) {
        return status == null ? "" : APPLY_STATUS.getOrDefault(status, "未知");
    }

    public static String noticeTargetText(String target) {
        return target == null || target.isEmpty() ? "全部" : NOTICE_TARGET.getOrDefault(target, "全部");
    }

    public static boolean validFaultType(String t) {
        return t != null && FAULT_TYPES.contains(t);
    }

    public static boolean validNoticeTarget(String t) {
        return t != null && NOTICE_TARGETS.contains(t);
    }

    public static boolean validGender(Integer g) {
        return g != null && (g == 1 || g == 2);
    }

    public static boolean validRoleId(Integer r) {
        return r != null && r >= 1 && r <= 5;
    }
}
