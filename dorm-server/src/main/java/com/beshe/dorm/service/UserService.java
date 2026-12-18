package com.beshe.dorm.service;

import com.beshe.dorm.common.PageResult;

import java.util.List;
import java.util.Map;

public interface UserService {

    PageResult<Map<String, Object>> page(int pageNum, int pageSize, String username, String realName,
                                         Integer roleId, String className, Integer status);

    void create(Map<String, Object> body);

    void update(Integer id, Map<String, Object> body);

    void delete(Integer id);

    void resetPassword(Integer id);

    void resetStudentPassword(Integer studentId);

    List<Map<String, Object>> repairmen();
}
