package com.beshe.dorm.service.impl;

import com.beshe.dorm.common.MapUtil;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.entity.DormBuilding;
import com.beshe.dorm.entity.DormRoom;
import com.beshe.dorm.exception.BizException;
import com.beshe.dorm.mapper.DormBuildingMapper;
import com.beshe.dorm.mapper.DormRoomMapper;
import com.beshe.dorm.mapper.StudentInfoMapper;
import com.beshe.dorm.service.RoomService;
import com.beshe.dorm.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;
import com.beshe.dorm.common.Menu;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RoomServiceImpl implements RoomService {

    @Autowired
    private DormRoomMapper dormRoomMapper;

    @Autowired
    private DormBuildingMapper dormBuildingMapper;

    @Autowired
    private StudentInfoMapper studentInfoMapper;

    @Override
    public PageResult<Map<String, Object>> page(int pageNum, int pageSize, Integer buildingId,
                                                String roomNo, Integer floor) {
        Integer ownBuildingId = UserContext.dormBuildingId();
        if (ownBuildingId != null) {
            buildingId = ownBuildingId;
        }
        Map<String, Object> params = new HashMap<>();
        params.put("buildingId", buildingId);
        params.put("roomNo", roomNo);
        params.put("floor", floor);
        params.put("offset", (pageNum - 1) * pageSize);
        params.put("size", pageSize);
        List<Map<String, Object>> list = dormRoomMapper.selectPage(params);
        long total = dormRoomMapper.countPage(params);
        return new PageResult<>(list, total);
    }

    @Override
    public List<Map<String, Object>> all(Integer buildingId) {
        Integer ownBuildingId = UserContext.dormBuildingId();
        if (ownBuildingId != null) {
            buildingId = ownBuildingId;
        }
        List<Map<String, Object>> rows = dormRoomMapper.selectAll(buildingId);
        List<String> classes = UserContext.counselorClasses();
        if (classes != null) {
            if (classes.isEmpty()) return List.of();
            var allowed = new java.util.HashSet<>(studentInfoMapper.selectRoomIdsByClassNames(classes));
            rows.removeIf(row -> !allowed.contains(row.get("roomId")));
        }
        boolean showBeds = UserContext.has(Menu.CHECK_IN);
        Map<Object, List<Map<String, Object>>> beds = new HashMap<>();
        if (showBeds) {
            for (var resident : studentInfoMapper.bedList(buildingId)) {
                beds.computeIfAbsent(resident.get("roomId"), key -> new ArrayList<>()).add(resident);
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> m : rows) {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("id", m.get("roomId"));
            out.put("floor", m.get("floor"));
            if (showBeds) {
                var residents = beds.getOrDefault(m.get("roomId"), List.of());
                out.put("beds", residents);
            }
            out.put("roomNo", m.get("roomNo"));
            out.put("buildingId", m.get("buildingId"));
            out.put("buildingName", m.get("buildingName"));
            out.put("bedCount", m.get("bedCount"));
            out.put("usedBeds", showBeds ? beds.getOrDefault(m.get("roomId"), List.of()).size() : m.get("usedBeds"));
            String buildingNameStr = m.get("buildingName") == null ? "" : String.valueOf(m.get("buildingName"));
            String roomNoStr = m.get("roomNo") == null ? "" : String.valueOf(m.get("roomNo"));
            out.put("fullRoomNo", buildingNameStr + roomNoStr);
            result.add(out);
        }
        return result;
    }

    @Override
    public void create(Map<String, Object> body) {
        Integer buildingId = MapUtil.getInt(body, "buildingId");
        Integer ownBuildingId = UserContext.dormBuildingId();
        if (ownBuildingId != null) {
            buildingId = ownBuildingId;
        }
        String roomNo = MapUtil.getStr(body, "roomNo");
        if (buildingId == null) {
            throw new BizException(400, "请选择楼栋");
        }
        if (roomNo == null) {
            throw new BizException(400, "宿舍号不能为空");
        }
        DormBuilding building = dormBuildingMapper.selectById(buildingId);
        if (building == null) {
            throw new BizException("楼栋不存在");
        }
        if (dormRoomMapper.countByBuildingAndRoomNo(buildingId, roomNo, null) > 0) {
            throw new BizException("该楼栋下宿舍号已存在");
        }
        DormRoom room = new DormRoom();
        room.setRoomNo(roomNo);
        room.setBuildingId(buildingId);
        Integer floor = MapUtil.getInt(body, "floor");
        room.setFloor(floor == null ? 1 : floor);
        Integer bedCount = MapUtil.getInt(body, "bedCount");
        if (bedCount != null && (bedCount < 1 || bedCount > 100)) throw new BizException("床位数应为 1 至 100");
        room.setBedCount(bedCount == null ? 4 : bedCount);
        room.setRemark(MapUtil.getStr(body, "remark") == null ? "" : MapUtil.getStr(body, "remark"));
        dormRoomMapper.insert(room);
    }

    @Override
    @Transactional
    public void update(Integer id, Map<String, Object> body) {
        DormRoom room = dormRoomMapper.lockRoom(id);
        if (room == null) {
            throw new BizException("宿舍不存在");
        }
        checkBuildingAccess(room.getBuildingId());
        String roomNo = MapUtil.getStr(body, "roomNo");
        Integer bedCount = MapUtil.getInt(body, "bedCount");
        if (roomNo == null) {
            throw new BizException(400, "宿舍号不能为空");
        }
        if (bedCount == null) {
            throw new BizException(400, "床位数不能为空");
        }
        if (dormRoomMapper.countByBuildingAndRoomNo(room.getBuildingId(), roomNo, id) > 0) {
            throw new BizException("该楼栋下宿舍号已存在");
        }
        if (bedCount < 1 || bedCount > 100) throw new BizException("床位数应为 1 至 100");
        for (var student : studentInfoMapper.lockResidents(id)) {
            if (student.getBedNo() > bedCount) throw new BizException("请先调整 " + student.getBedNo() + " 号床的学生");
        }
        room.setRoomNo(roomNo);
        Integer floor = MapUtil.getInt(body, "floor");
        if (floor != null) {
            room.setFloor(floor);
        }
        room.setBedCount(bedCount);
        room.setRemark(MapUtil.getStr(body, "remark") == null ? "" : MapUtil.getStr(body, "remark"));
        dormRoomMapper.update(room);
    }

    @Override
    @Transactional
    public void delete(Integer id) {
        DormRoom room = dormRoomMapper.lockRoom(id);
        if (room == null) {
            throw new BizException("宿舍不存在");
        }
        checkBuildingAccess(room.getBuildingId());
        if (!studentInfoMapper.lockResidents(id).isEmpty()) {
            throw new BizException("该宿舍有学生入住，无法删除");
        }
        dormRoomMapper.deleteById(id);
    }

    private void checkBuildingAccess(Integer buildingId) {
        Integer ownBuildingId = UserContext.dormBuildingId();
        if (ownBuildingId != null && !ownBuildingId.equals(buildingId)) {
            throw new BizException("无权操作其他楼栋");
        }
    }
}
