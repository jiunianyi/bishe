package com.beshe.dorm.service;

import com.beshe.dorm.common.PageResult;

import java.util.List;
import java.util.Map;

public interface RepairService {

    Map<String, Object> create(Map<String, Object> body);

    PageResult<Map<String, Object>> my(int pageNum, int pageSize, Integer status);

    PageResult<Map<String, Object>> page(int pageNum, int pageSize, Integer status, String faultType,
                                         String roomNo, String orderNo);

    PageResult<Map<String, Object>> worker(int pageNum, int pageSize, Integer status);

    List<Map<String, Object>> recentActivity();

    Map<String, Object> detail(Integer id);

    java.nio.file.Path image(Integer id);

    void audit(Integer id, Boolean pass, String remark);

    void assign(Integer id, Integer repairUserId);

    void start(Integer id);

    void finish(Integer id, String repairResult, String material);

    void accept(Integer id);

    List<Map<String, Object>> logs(Integer id);
}
