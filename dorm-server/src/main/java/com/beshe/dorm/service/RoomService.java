package com.beshe.dorm.service;

import com.beshe.dorm.common.PageResult;

import java.util.List;
import java.util.Map;

public interface RoomService {

    PageResult<Map<String, Object>> page(int pageNum, int pageSize, Integer buildingId,
                                         String roomNo, Integer floor);

    List<Map<String, Object>> all(Integer buildingId);

    void create(Map<String, Object> body);

    void update(Integer id, Map<String, Object> body);

    void delete(Integer id);
}
