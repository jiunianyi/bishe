package com.beshe.dorm.mapper;

import com.beshe.dorm.entity.StudentInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface StudentInfoMapper {

    List<Map<String, Object>> selectPage(Map<String, Object> params);

    List<String> selectClassNames();

    List<String> selectClassScopes();

    long countPage(Map<String, Object> params);

    StudentInfo selectById(Integer studentId);

    StudentInfo selectByUserId(Integer userId);

    StudentInfo selectByStudentNo(String studentNo);

    int insert(StudentInfo student);

    int update(StudentInfo student);

    int deleteById(Integer studentId);

    @Select("SELECT * FROM student_info WHERE student_id=#{id} FOR UPDATE")
    StudentInfo lockStudent(Integer id);

    @Select("SELECT * FROM student_info WHERE room_id=#{id} ORDER BY bed_no FOR UPDATE")
    List<StudentInfo> lockResidents(Integer id);

    @Select("""
        SELECT s.student_id AS studentId, s.room_id AS roomId, s.bed_no AS bedNo,
               s.bed_confirmed AS bedConfirmed, s.name, s.student_no AS studentNo
        FROM student_info s JOIN dorm_room r ON r.room_id=s.room_id
        WHERE (#{buildingId} IS NULL OR r.building_id=#{buildingId})
        ORDER BY s.bed_no
        """)
    List<Map<String,Object>> bedList(@Param("buildingId") Integer buildingId);

    @Update("UPDATE student_info SET bed_no=#{bed},bed_confirmed=1 WHERE student_id=#{id}")
    void setBed(@Param("id") Integer id, @Param("bed") Integer bed);

    int updateRoom(@Param("studentId") Integer studentId,
                   @Param("roomId") Integer roomId,
                   @Param("bedNo") Integer bedNo,
                   @Param("checkinTime") Date checkinTime);

    int clearRoom(Integer studentId);

    int updateUserId(@Param("studentId") Integer studentId, @Param("userId") Integer userId);

    List<Map<String, Object>> selectRoommates(@Param("roomId") Integer roomId,
                                              @Param("excludeStudentId") Integer excludeStudentId);

    List<Integer> selectRoomIdsByClassNames(@Param("classNames") List<String> classNames);

    long countBusinessRefs(Integer studentId);
}
