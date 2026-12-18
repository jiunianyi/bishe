package com.beshe.dorm.mapper;

import com.beshe.dorm.entity.DormRoom;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface DormRoomMapper {

    @org.apache.ibatis.annotations.Select("SELECT * FROM dorm_room WHERE room_id=#{id} FOR UPDATE")
    DormRoom lockRoom(Integer id);

    List<Map<String, Object>> selectPage(Map<String, Object> params);

    long countPage(Map<String, Object> params);

    List<Map<String, Object>> selectAll(@Param("buildingId") Integer buildingId);

    DormRoom selectById(Integer roomId);

    int insert(DormRoom room);

    int update(DormRoom room);

    int deleteById(Integer roomId);

    long countStudentsByRoom(Integer roomId);

    int updateUsedBeds(Integer roomId);

    long countByBuildingAndRoomNo(@Param("buildingId") Integer buildingId,
                                  @Param("roomNo") String roomNo,
                                  @Param("excludeRoomId") Integer excludeRoomId);
}
