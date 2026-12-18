package com.beshe.dorm.mapper;

import com.beshe.dorm.entity.RepairOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

@Mapper
public interface RepairOrderMapper {

    int insert(RepairOrder order);

    RepairOrder selectById(Integer orderId);

    Map<String, Object> selectDetailById(Integer orderId);

    List<Map<String, Object>> selectPage(Map<String, Object> params);

    List<Map<String, Object>> recentActivity(Map<String, Object> params);

    long countPage(Map<String, Object> params);

    List<Map<String, Object>> selectByUser(Map<String, Object> params);

    long countByUser(Map<String, Object> params);

    List<Map<String, Object>> selectByWorker(Map<String, Object> params);

    long countByWorker(Map<String, Object> params);

    long countByUserId(Integer userId);

    int updateAudit(@Param("orderId") Integer orderId,
                    @Param("status") Integer status,
                    @Param("auditRemark") String auditRemark,
                    @Param("auditTime") Date auditTime);

    int updateAssign(@Param("orderId") Integer orderId,
                     @Param("repairUserId") Integer repairUserId,
                     @Param("assignTime") Date assignTime);

    int updateFinish(@Param("orderId") Integer orderId,
                     @Param("repairResult") String repairResult,
                     @Param("material") String material,
                     @Param("finishTime") Date finishTime);

    int updateAccept(@Param("orderId") Integer orderId, @Param("acceptTime") Date acceptTime);
}
