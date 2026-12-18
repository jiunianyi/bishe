package com.beshe.dorm.mapper;

import com.beshe.dorm.entity.DormBuilding;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface DormBuildingMapper {

    List<Map<String, Object>> selectList(@Param("buildingName") String buildingName,
                                         @Param("buildingId") Integer buildingId);

    DormBuilding selectById(Integer buildingId);

    int insert(DormBuilding building);

    int update(DormBuilding building);

    int deleteById(Integer buildingId);

    long countRooms(Integer buildingId);

    long countByCode(@Param("buildingCode") String buildingCode,
                     @Param("excludeBuildingId") Integer excludeBuildingId);
}
