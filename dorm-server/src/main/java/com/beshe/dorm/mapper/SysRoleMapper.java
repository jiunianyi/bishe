package com.beshe.dorm.mapper;

import com.beshe.dorm.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface SysRoleMapper {

    List<SysRole> selectAll();

    SysRole selectById(Integer roleId);

    int update(SysRole role);
}
