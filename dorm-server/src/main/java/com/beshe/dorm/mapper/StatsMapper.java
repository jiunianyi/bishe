package com.beshe.dorm.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface StatsMapper {

    Map<String, Object> selectOverviewAll();

    Map<String, Object> selectOverviewScoped(@Param("classNames") List<String> classNames);

    Map<String, Object> selectOverviewBuilding(@Param("buildingId") Integer buildingId);

    List<Map<String, Object>> selectOccupancyAll();

    List<Map<String, Object>> selectOccupancyScoped(@Param("classNames") List<String> classNames);

    List<Map<String, Object>> selectOccupancyBuilding(@Param("buildingId") Integer buildingId);

    List<Map<String, Object>> selectClassDistribution(Map<String, Object> params);

    List<Map<String, Object>> selectRepairType(Map<String, Object> params);

    List<Map<String, Object>> selectRepairStatus(Map<String, Object> params);

    Map<String, Object> selectRepairEfficiency(Map<String, Object> params);

    List<Map<String, Object>> selectHealthTrend(Map<String, Object> params);
}
