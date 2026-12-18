package com.beshe.dorm.service.impl;

import com.beshe.dorm.common.Dicts;
import com.beshe.dorm.common.Menu;
import com.beshe.dorm.common.MapUtil;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.entity.DormBuilding;
import com.beshe.dorm.entity.DormRoom;
import com.beshe.dorm.entity.StayApply;
import com.beshe.dorm.entity.StudentInfo;
import com.beshe.dorm.exception.BizException;
import com.beshe.dorm.mapper.DormBuildingMapper;
import com.beshe.dorm.mapper.DormRoomMapper;
import com.beshe.dorm.mapper.StayApplyMapper;
import com.beshe.dorm.mapper.StudentInfoMapper;
import com.beshe.dorm.service.StayService;
import com.beshe.dorm.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StayServiceImpl implements StayService {

    @Autowired
    private StudentInfoMapper studentInfoMapper;

    @Autowired
    private DormRoomMapper dormRoomMapper;

    @Autowired
    private DormBuildingMapper dormBuildingMapper;

    @Autowired
    private StayApplyMapper stayApplyMapper;

    @Override
    public Map<String, Object> my(Integer studentId) {
        UserContext.LoginUser u = UserContext.get();
        StudentInfo student = null;
        if (u.getRoleId() == 1) {
            student = studentInfoMapper.selectByUserId(u.getUserId());
        } else if (u.getRoleId() == 2 || u.getRoleId() == 3 || u.getRoleId() == 5) {
            if (studentId != null) {
                student = studentInfoMapper.selectById(studentId);
            } else {
                student = studentInfoMapper.selectByUserId(u.getUserId());
            }
        } else {
            throw new BizException(403, "无权限查看住宿信息");
        }
        if (student == null) {
            throw new BizException("未找到学生信息");
        }
        if (u.getRoleId() == 3) {
            List<String> classes = UserContext.counselorClasses();
            if (classes == null || !classes.contains(student.getClassName())) {
                throw new BizException(403, "无权查看该学生信息");
            }
        } else if (u.getRoleId() == 2) {
            if (student.getRoomId() != null) {
                DormRoom room = dormRoomMapper.selectById(student.getRoomId());
                Integer ownBuildingId = UserContext.dormBuildingId();
                if (room == null || (ownBuildingId != null && !ownBuildingId.equals(room.getBuildingId()))) {
                    throw new BizException(403, "无权查看该学生信息");
                }
            }
        }

        Map<String, Object> studentMap = new LinkedHashMap<>();
        studentMap.put("studentId", student.getStudentId());
        studentMap.put("studentNo", student.getStudentNo());
        studentMap.put("name", student.getName());
        studentMap.put("gender", student.getGender());
        studentMap.put("className", student.getClassName());
        studentMap.put("roomId", student.getRoomId());
        studentMap.put("bedNo", student.getBedNo());
        studentMap.put("bedConfirmed", student.getBedConfirmed());
        studentMap.put("checkinTime", student.getCheckinTime());
        studentMap.put("status", student.getStatus());

        Map<String, Object> roomMap = null;
        List<Map<String, Object>> roommates = new ArrayList<>();
        if (student.getRoomId() != null) {
            DormRoom room = dormRoomMapper.selectById(student.getRoomId());
            if (room != null) {
                roomMap = new LinkedHashMap<>();
                roomMap.put("roomId", room.getRoomId());
                roomMap.put("roomNo", room.getRoomNo());
                roomMap.put("buildingId", room.getBuildingId());
                DormBuilding building = dormBuildingMapper.selectById(room.getBuildingId());
                roomMap.put("buildingName", building == null ? "" : building.getBuildingName());
                roomMap.put("bedCount", room.getBedCount());
                roomMap.put("usedBeds", dormRoomMapper.countStudentsByRoom(room.getRoomId()));
                roomMap.put("floor", room.getFloor());
                if (u.getRoleId() != 3) roommates = studentInfoMapper.selectRoommates(room.getRoomId(), student.getStudentId());
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("student", studentMap);
        data.put("room", roomMap);
        data.put("roommates", roommates);
        return data;
    }

    @Override
    public List<Map<String, Object>> myApplies() {
        Integer userId = UserContext.userId();
        List<Map<String, Object>> list = stayApplyMapper.selectByUserId(userId);
        list.removeIf(row -> !UserContext.has(MapUtil.getInt(row, "type") == 1 ? Menu.TRANSFER : Menu.MY_STAY));
        for (Map<String, Object> m : list) {
            m.put("typeText", Dicts.applyTypeText(MapUtil.getInt(m, "type")));
            m.put("statusText", Dicts.applyStatusText(MapUtil.getInt(m, "status")));
        }
        return list;
    }

    @Override
    public void apply(Map<String, Object> body) {
        Integer type = MapUtil.getInt(body, "type");
        if (type == null || (type != 1 && type != 2)) {
            throw new BizException(400, "申请类型不合法");
        }
        UserContext.require(type == 1 ? Menu.TRANSFER : Menu.MY_STAY);
        String reason = MapUtil.getStr(body, "reason");
        if (reason == null) {
            throw new BizException(400, "申请原因不能为空");
        }
        UserContext.LoginUser u = UserContext.get();
        StudentInfo student = studentInfoMapper.selectByUserId(u.getUserId());
        if (student == null) {
            throw new BizException("未找到学生信息");
        }
        StayApply apply = new StayApply();
        apply.setStudentId(student.getStudentId());
        apply.setUserId(u.getUserId());
        apply.setType(type);
        apply.setReason(reason);
        if (type == 1) {
            Integer targetRoomId = MapUtil.getInt(body, "targetRoomId");
            if (targetRoomId == null) {
                throw new BizException(400, "调宿申请必须选择目标宿舍");
            }
            DormRoom target = dormRoomMapper.selectById(targetRoomId);
            if (target == null) {
                throw new BizException("目标宿舍不存在");
            }
            if (student.getRoomId() != null && student.getRoomId().equals(targetRoomId)) {
                throw new BizException("目标宿舍与当前宿舍相同");
            }
            long used = dormRoomMapper.countStudentsByRoom(targetRoomId);
            if (used >= target.getBedCount()) {
                throw new BizException("目标宿舍已满员");
            }
            apply.setTargetRoomId(targetRoomId);
        } else {
            if (student.getRoomId() == null) {
                throw new BizException("未入住宿舍，无法申请退宿");
            }
            apply.setTargetRoomId(null);
        }
        stayApplyMapper.insert(apply);
    }

    @Override
    public PageResult<Map<String, Object>> applies(int pageNum, int pageSize, Integer type, Integer status) {
        Map<String, Object> params = new HashMap<>();
        params.put("type", type);
        params.put("status", status);
        params.put("dormBuildingId", UserContext.dormBuildingId());
        params.put("offset", (pageNum - 1) * pageSize);
        params.put("size", pageSize);
        List<Map<String, Object>> list = stayApplyMapper.selectPage(params);
        long total = stayApplyMapper.countPage(params);
        for (Map<String, Object> m : list) {
            m.put("typeText", Dicts.applyTypeText(MapUtil.getInt(m, "type")));
            m.put("statusText", Dicts.applyStatusText(MapUtil.getInt(m, "status")));
        }
        return new PageResult<>(list, total);
    }

    @Override
    @Transactional
    public void audit(Integer id, Map<String, Object> body) {
        Integer status = MapUtil.getInt(body, "status");
        if (status == null || (status != 1 && status != 2)) {
            throw new BizException(400, "审核结果不合法");
        }
        String auditRemark = MapUtil.getStr(body, "auditRemark");
        if (auditRemark == null) {
            auditRemark = "";
        }
        StayApply apply = stayApplyMapper.selectById(id);
        if (apply == null) {
            throw new BizException("申请不存在");
        }
        if (apply.getStatus() != 0) {
            throw new BizException("该申请已审核");
        }
        StudentInfo student = studentInfoMapper.lockStudent(apply.getStudentId());
        if (student == null) {
            throw new BizException("学生不存在");
        }
        checkApplyBuildingAccess(student, apply);
        Date now = new Date();
        if (status == 1) {
            if (apply.getType() == 1) {
                DormRoom target = dormRoomMapper.lockRoom(apply.getTargetRoomId());
                if (target == null) {
                    throw new BizException("目标宿舍不存在");
                }
                if (target.getRoomId().equals(student.getRoomId())) throw new BizException("学生已在目标宿舍");
                int bed = freeBed(target, body);
                Integer oldRoomId = student.getRoomId();
                Date checkinTime = student.getCheckinTime() != null ? student.getCheckinTime() : now;
                studentInfoMapper.updateRoom(student.getStudentId(), target.getRoomId(), bed, checkinTime);
                if (oldRoomId != null) {
                    dormRoomMapper.updateUsedBeds(oldRoomId);
                }
                dormRoomMapper.updateUsedBeds(target.getRoomId());
            } else {
                if (student.getRoomId() == null) {
                    throw new BizException("该学生未入住，无法退宿");
                }
                Integer oldRoomId = student.getRoomId();
                studentInfoMapper.clearRoom(student.getStudentId());
                dormRoomMapper.updateUsedBeds(oldRoomId);
            }
        }
        stayApplyMapper.updateAudit(id, status, UserContext.userId(), auditRemark, now);
    }

    @Override
    @Transactional
    public void checkin(Map<String, Object> body) {
        Integer studentId = MapUtil.getInt(body, "studentId");
        Integer roomId = MapUtil.getInt(body, "roomId");
        if (studentId == null) {
            throw new BizException(400, "学生ID不能为空");
        }
        if (roomId == null) {
            throw new BizException(400, "宿舍ID不能为空");
        }
        StudentInfo student = studentInfoMapper.lockStudent(studentId);
        if (student == null) {
            throw new BizException("学生不存在");
        }
        if (student.getRoomId() != null) {
            throw new BizException("该学生已入住");
        }
        DormRoom room = dormRoomMapper.lockRoom(roomId);
        if (room == null) {
            throw new BizException("宿舍不存在");
        }
        checkBuildingAccess(room.getBuildingId());
        studentInfoMapper.updateRoom(studentId, roomId, freeBed(room, body), new Date());
        dormRoomMapper.updateUsedBeds(roomId);
    }

    @Override
    @Transactional
    public void checkout(Map<String, Object> body) {
        Integer studentId = MapUtil.getInt(body, "studentId");
        if (studentId == null) {
            throw new BizException(400, "学生ID不能为空");
        }
        StudentInfo student = studentInfoMapper.lockStudent(studentId);
        if (student == null) {
            throw new BizException("学生不存在");
        }
        if (student.getRoomId() == null) {
            throw new BizException("该学生未入住");
        }
        Integer oldRoomId = student.getRoomId();
        DormRoom room = dormRoomMapper.selectById(oldRoomId);
        if (room == null) {
            throw new BizException("宿舍不存在");
        }
        checkBuildingAccess(room.getBuildingId());
        studentInfoMapper.clearRoom(studentId);
        dormRoomMapper.updateUsedBeds(oldRoomId);
    }

    private Integer requestedBed(Map<String, Object> body, DormRoom room) {
        if (body.get("bedNo") == null) return null;
        Integer bed = MapUtil.getInt(body, "bedNo");
        if (bed == null || !bed.toString().equals(body.get("bedNo").toString()) || bed < 1 || bed > room.getBedCount()) {
            throw new BizException(400, "床号超出范围或格式错误");
        }
        return bed;
    }

    // 先锁定房间，再读取最新占用情况。唯一索引兜底防止重复分配。
    private int freeBed(DormRoom room, Map<String, Object> body) {
        Integer requested = requestedBed(body, room);
        var taken = new java.util.HashSet<Integer>();
        for (var s : studentInfoMapper.lockResidents(room.getRoomId())) taken.add(s.getBedNo());
        if (requested != null && taken.contains(requested)) throw new BizException(409, "该床位已被占用，请刷新");
        if (requested != null) return requested;
        for (int n = 1; n <= room.getBedCount(); n++) if (!taken.contains(n)) return n;
        throw new BizException("该宿舍已满员");
    }

    @Override
    @Transactional
    public void changeBed(Map<String, Object> body) {
        DormRoom room = dormRoomMapper.lockRoom(MapUtil.getInt(body, "roomId"));
        if (room == null) throw new BizException("宿舍不存在");
        checkBuildingAccess(room.getBuildingId());
        Integer bed = requestedBed(body, room);
        if (bed == null) throw new BizException("请选择床号");
        Integer id = MapUtil.getInt(body, "studentId");
        Integer old = MapUtil.getInt(body, "oldBedNo");
        var residents = studentInfoMapper.lockResidents(room.getRoomId());
        StudentInfo source = null, target = null;
        for (var s : residents) {
            if (s.getStudentId().equals(id) && s.getBedNo().equals(old)) source = s;
            if (bed.equals(s.getBedNo())) target = s;
        }
        if (source == null || !java.util.Objects.equals(target == null ? null : target.getStudentId(),
                MapUtil.getInt(body, "targetStudentId"))) {
            throw new BizException(409, "床位信息已变化，请刷新后重试");
        }
        if (target != null && !bed.equals(old)) {
            studentInfoMapper.setBed(id, null);
            studentInfoMapper.setBed(target.getStudentId(), old);
        }
        studentInfoMapper.setBed(id, bed);
    }

    private void checkBuildingAccess(Integer buildingId) {
        Integer ownBuildingId = UserContext.dormBuildingId();
        if (ownBuildingId != null && !ownBuildingId.equals(buildingId)) {
            throw new BizException(403, "无权操作其他楼栋");
        }
    }

    private void checkApplyBuildingAccess(StudentInfo student, StayApply apply) {
        Integer ownBuildingId = UserContext.dormBuildingId();
        if (ownBuildingId == null) {
            return;
        }
        Integer currentBuildingId = null;
        if (student.getRoomId() != null) {
            DormRoom current = dormRoomMapper.selectById(student.getRoomId());
            currentBuildingId = current == null ? null : current.getBuildingId();
        }
        Integer targetBuildingId = null;
        if (apply.getTargetRoomId() != null) {
            DormRoom target = dormRoomMapper.selectById(apply.getTargetRoomId());
            targetBuildingId = target == null ? null : target.getBuildingId();
        }
        if ((student.getRoomId() != null && !ownBuildingId.equals(currentBuildingId))
                || (apply.getTargetRoomId() != null && !ownBuildingId.equals(targetBuildingId))
                || (currentBuildingId == null && targetBuildingId == null)) {
            throw new BizException(403, "无权操作其他楼栋");
        }
    }
}
