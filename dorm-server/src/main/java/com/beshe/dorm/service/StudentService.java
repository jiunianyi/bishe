package com.beshe.dorm.service;

import com.beshe.dorm.common.PageResult;

import java.util.List;
import java.util.Map;

public interface StudentService {

    PageResult<Map<String, Object>> page(int pageNum, int pageSize, String name, String studentNo,
                                         String className, Integer buildingId, Integer roomId,
                                         Boolean onlyNoRoom);

    PageResult<Map<String, Object>> candidates(int pageNum, int pageSize, boolean checkin);

    List<String> classes();

    void create(Map<String, Object> body);

    void update(Integer id, Map<String, Object> body);

    void delete(Integer id);

    void openAccount(Integer id);
}
