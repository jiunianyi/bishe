package com.beshe.dorm.mapper;

import com.beshe.dorm.entity.StayApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface StayApplyMapper {

    int insert(StayApply apply);

    StayApply selectById(Integer applyId);

    List<Map<String, Object>> selectByUserId(Integer userId);

    List<Map<String, Object>> selectPage(Map<String, Object> params);

    long countPage(Map<String, Object> params);

    int updateAudit(@Param("applyId") Integer applyId,
                    @Param("status") Integer status,
                    @Param("auditUserId") Integer auditUserId,
                    @Param("auditRemark") String auditRemark,
                    @Param("auditTime") Date auditTime);

    long countByStudentId(Integer studentId);
}
