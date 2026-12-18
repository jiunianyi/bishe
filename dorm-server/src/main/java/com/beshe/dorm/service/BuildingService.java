package com.beshe.dorm.service;

import java.util.List;
import java.util.Map;

public interface BuildingService {

    List<Map<String, Object>> list(String buildingName);

    void create(Map<String, Object> body);

    void update(Integer id, Map<String, Object> body);

    void delete(Integer id);
}
