package com.beshe.dorm.mapper;

import com.beshe.dorm.entity.RepairLog;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

@Mapper
public interface RepairLogMapper {

    int insert(RepairLog log);

    List<Map<String, Object>> selectByOrderId(Integer orderId);
}
