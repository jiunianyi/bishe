package com.beshe.dorm.mapper;

import com.beshe.dorm.entity.HealthRecord;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

@Mapper
public interface HealthRecordMapper {

    int insert(HealthRecord record);

    List<Map<String, Object>> selectPage(Map<String, Object> params);

    long countPage(Map<String, Object> params);

    Map<String, Object> selectOverallStats(Map<String, Object> params);

    List<Map<String, Object>> selectBuildingStats(Map<String, Object> params);

    List<Map<String, Object>> selectTrend(Map<String, Object> params);
}
