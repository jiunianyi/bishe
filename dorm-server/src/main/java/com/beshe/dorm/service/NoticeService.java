package com.beshe.dorm.service;

import com.beshe.dorm.common.PageResult;

import java.util.Map;

public interface NoticeService {

    PageResult<Map<String, Object>> page(int pageNum, int pageSize, String keyword, Integer excludeId);

    PageResult<Map<String, Object>> published(int pageNum, int pageSize);

    Map<String, Object> detail(Integer id);

    void create(Map<String, Object> body);

    void delete(Integer id);
}
