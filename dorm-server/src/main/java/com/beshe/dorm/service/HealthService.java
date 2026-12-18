package com.beshe.dorm.service;

import com.beshe.dorm.common.PageResult;

import java.util.Map;

public interface HealthService {

    void create(Map<String, Object> body);

    PageResult<Map<String, Object>> page(int pageNum, int pageSize, Integer buildingId, Integer roomId,
                                         String startDate, String endDate);

    Map<String, Object> stats(Integer buildingId, String startDate, String endDate);
}
