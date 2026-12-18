package com.beshe.dorm.service;

import com.beshe.dorm.common.PageResult;

import java.util.List;
import java.util.Map;

public interface StayService {

    Map<String, Object> my(Integer studentId);

    List<Map<String, Object>> myApplies();

    void apply(Map<String, Object> body);

    PageResult<Map<String, Object>> applies(int pageNum, int pageSize, Integer type, Integer status);

    void audit(Integer id, Map<String, Object> body);

    void changeBed(Map<String, Object> body);

    void checkin(Map<String, Object> body);

    void checkout(Map<String, Object> body);
}
