package com.beshe.dorm.service;

import com.beshe.dorm.entity.SysRole;

import java.util.List;
import java.util.Map;

public interface RoleService {

    List<SysRole> list();

    void update(Integer id, Map<String, Object> body);
}
