package com.beshe.dorm.service;

import java.util.List;
import java.util.Map;

public interface StatsService {

    Map<String, Object> overview();

    List<Map<String, Object>> occupancy();

    List<Map<String, Object>> classDistribution();

    List<Map<String, Object>> repairType();

    List<Map<String, Object>> repairStatus();

    Map<String, Object> repairEfficiency();

    List<Map<String, Object>> healthTrend();
}
