package com.beshe.dorm.mapper;

import com.beshe.dorm.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface SysUserMapper {

    SysUser selectByUsername(String username);

    SysUser selectById(Integer userId);

    List<Map<String, Object>> selectPage(Map<String, Object> params);

    long countPage(Map<String, Object> params);

    int insert(SysUser user);

    int update(SysUser user);

    int deleteById(Integer userId);

    int updatePassword(@Param("userId") Integer userId, @Param("password") String password);

    List<Map<String, Object>> selectRepairmen();

    long countBusinessRefs(Integer userId);
}
