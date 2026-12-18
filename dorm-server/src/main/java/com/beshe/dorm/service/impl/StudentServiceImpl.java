package com.beshe.dorm.service.impl;

import com.beshe.dorm.common.Dicts;
import com.beshe.dorm.common.MapUtil;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.entity.StudentInfo;
import com.beshe.dorm.entity.SysUser;
import com.beshe.dorm.exception.BizException;
import com.beshe.dorm.mapper.StudentInfoMapper;
import com.beshe.dorm.mapper.DormRoomMapper;
import com.beshe.dorm.mapper.SysUserMapper;
import com.beshe.dorm.service.StudentService;
import com.beshe.dorm.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.TreeSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StudentServiceImpl implements StudentService {

    @Autowired
    private StudentInfoMapper studentInfoMapper;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private DormRoomMapper dormRoomMapper;

    private void requireScope(StudentInfo student) {
        Integer own = UserContext.dormBuildingId();
        if (own != null && student.getRoomId() != null) {
            var room = dormRoomMapper.selectById(student.getRoomId());
            if (room == null || !own.equals(room.getBuildingId())) {
                throw new BizException(403, "无权操作其他楼栋的学生");
            }
        }
    }

    @Override
    public PageResult<Map<String, Object>> page(int pageNum, int pageSize, String name, String studentNo,
                                                String className, Integer buildingId, Integer roomId,
                                                Boolean onlyNoRoom) {
        Map<String, Object> params = new HashMap<>();
        params.put("name", name);
        params.put("studentNo", studentNo);
        params.put("className", className);
        params.put("buildingId", buildingId);
        params.put("roomId", roomId);
        params.put("onlyNoRoom", onlyNoRoom);
        params.put("dormBuildingId", UserContext.dormBuildingId());
        List<String> classes = UserContext.counselorClasses();
        if (classes != null) {
            params.put("scoped", true);
            params.put("classNames", classes);
        } else {
            params.put("scoped", false);
        }
        return queryPage(params, pageNum, pageSize);
    }

    @Override
    public PageResult<Map<String, Object>> candidates(int pageNum, int pageSize, boolean checkin) {
        Map<String, Object> params = new HashMap<>();
        params.put("onlyNoRoom", checkin);
        params.put("onlyOccupied", !checkin);
        params.put("dormBuildingId", UserContext.dormBuildingId());
        return queryPage(params, pageNum, pageSize);
    }

    private PageResult<Map<String, Object>> queryPage(Map<String, Object> params, int pageNum, int pageSize) {
        params.put("offset", (pageNum - 1) * pageSize);
        params.put("size", pageSize);
        List<Map<String, Object>> list = studentInfoMapper.selectPage(params);
        long total = studentInfoMapper.countPage(params);
        return new PageResult<>(list, total);
    }

    @Override
    public List<String> classes() {
        TreeSet<String> names = new TreeSet<>(studentInfoMapper.selectClassNames());
        for (String scope : studentInfoMapper.selectClassScopes()) {
            for (String name : scope.split(",")) {
                if (!name.isBlank()) names.add(name.trim());
            }
        }
        return new ArrayList<>(names);
    }

    @Override
    @Transactional
    public void create(Map<String, Object> body) {
        String studentNo = MapUtil.getStr(body, "studentNo");
        String name = MapUtil.getStr(body, "name");
        String className = MapUtil.getStr(body, "className");
        if (studentNo == null) {
            throw new BizException(400, "学号不能为空");
        }
        if (name == null) {
            throw new BizException(400, "姓名不能为空");
        }
        if (className == null) {
            throw new BizException(400, "班级不能为空");
        }
        if (studentInfoMapper.selectByStudentNo(studentNo) != null) {
            throw new BizException("学号已存在");
        }
        Integer gender = MapUtil.getInt(body, "gender");
        if (gender == null) {
            gender = 1;
        }
        if (!Dicts.validGender(gender)) {
            throw new BizException(400, "性别不合法");
        }
        StudentInfo student = new StudentInfo();
        student.setStudentNo(studentNo);
        student.setName(name);
        student.setGender(gender);
        student.setClassName(className);
        student.setStatus(1);
        studentInfoMapper.insert(student);
        if (UserContext.get().getRoleId() == 5) {
            createAccount(student);
        }
    }

    @Override
    public void update(Integer id, Map<String, Object> body) {
        StudentInfo student = studentInfoMapper.selectById(id);
        if (student == null) {
            throw new BizException("学生不存在");
        }
        requireScope(student);
        String name = MapUtil.getStr(body, "name");
        String className = MapUtil.getStr(body, "className");
        if (name == null) {
            throw new BizException(400, "姓名不能为空");
        }
        if (className == null) {
            throw new BizException(400, "班级不能为空");
        }
        Integer gender = MapUtil.getInt(body, "gender");
        if (gender != null && !Dicts.validGender(gender)) {
            throw new BizException(400, "性别不合法");
        }
        student.setName(name);
        student.setClassName(className);
        if (gender != null) {
            student.setGender(gender);
        }
        studentInfoMapper.update(student);
    }

    @Override
    @Transactional
    public void delete(Integer id) {
        StudentInfo student = studentInfoMapper.lockStudent(id);
        if (student == null) {
            throw new BizException("学生不存在");
        }
        requireScope(student);
        if (student.getRoomId() != null) {
            throw new BizException("该学生已入住，无法删除");
        }
        if (studentInfoMapper.countBusinessRefs(id) > 0) {
            throw new BizException("该学生存在业务数据，无法删除");
        }
        studentInfoMapper.deleteById(id);
    }

    @Override
    @Transactional
    public void openAccount(Integer id) {
        StudentInfo student = studentInfoMapper.selectById(id);
        if (student == null) {
            throw new BizException("学生不存在");
        }
        requireScope(student);
        if (student.getUserId() != null) {
            throw new BizException("该学生已开通账号");
        }
        createAccount(student);
    }

    private void createAccount(StudentInfo student) {
        if (sysUserMapper.selectByUsername(student.getStudentNo()) != null) {
            throw new BizException("该学号已存在登录账号");
        }
        SysUser user = new SysUser();
        user.setUsername(student.getStudentNo());
        user.setPassword(DigestUtils.md5DigestAsHex("123456".getBytes(StandardCharsets.UTF_8)));
        user.setRealName(student.getName());
        user.setRoleId(1);
        user.setPhone("");
        user.setClassScope("");
        user.setStatus(1);
        sysUserMapper.insert(user);
        studentInfoMapper.updateUserId(student.getStudentId(), user.getUserId());
    }
}
