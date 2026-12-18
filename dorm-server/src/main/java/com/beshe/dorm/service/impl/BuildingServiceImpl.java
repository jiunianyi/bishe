package com.beshe.dorm.service.impl;

import com.beshe.dorm.common.MapUtil;
import com.beshe.dorm.entity.DormBuilding;
import com.beshe.dorm.exception.BizException;
import com.beshe.dorm.mapper.DormBuildingMapper;
import com.beshe.dorm.service.BuildingService;
import com.beshe.dorm.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class BuildingServiceImpl implements BuildingService {

    @Autowired
    private DormBuildingMapper dormBuildingMapper;

    @Override
    public List<Map<String, Object>> list(String buildingName) {
        return dormBuildingMapper.selectList(buildingName, UserContext.dormBuildingId());
    }

    @Override
    public void create(Map<String, Object> body) {
        String buildingName = MapUtil.getStr(body, "buildingName");
        String buildingCode = MapUtil.getStr(body, "buildingCode");
        if (buildingName == null) {
            throw new BizException(400, "楼栋名称不能为空");
        }
        if (buildingCode == null) {
            throw new BizException(400, "楼栋编号不能为空");
        }
        if (dormBuildingMapper.countByCode(buildingCode, null) > 0) {
            throw new BizException("楼栋编号已存在");
        }
        DormBuilding building = new DormBuilding();
        building.setBuildingName(buildingName);
        building.setBuildingCode(buildingCode);
        Integer floorCount = MapUtil.getInt(body, "floorCount");
        building.setFloorCount(floorCount == null ? 6 : floorCount);
        building.setRemark(MapUtil.getStr(body, "remark") == null ? "" : MapUtil.getStr(body, "remark"));
        dormBuildingMapper.insert(building);
    }

    private void requireBuilding(Integer id) {
        Integer own = UserContext.dormBuildingId();
        if (own != null && !own.equals(id)) throw new BizException(403, "只能操作负责的楼栋");
    }

    @Override
    public void update(Integer id, Map<String, Object> body) {
        requireBuilding(id);
        DormBuilding building = dormBuildingMapper.selectById(id);
        if (building == null) {
            throw new BizException("楼栋不存在");
        }
        String buildingName = MapUtil.getStr(body, "buildingName");
        String buildingCode = MapUtil.getStr(body, "buildingCode");
        if (buildingName == null) {
            throw new BizException(400, "楼栋名称不能为空");
        }
        if (buildingCode == null) {
            throw new BizException(400, "楼栋编号不能为空");
        }
        if (dormBuildingMapper.countByCode(buildingCode, id) > 0) {
            throw new BizException("楼栋编号已存在");
        }
        building.setBuildingName(buildingName);
        building.setBuildingCode(buildingCode);
        Integer floorCount = MapUtil.getInt(body, "floorCount");
        building.setFloorCount(floorCount == null ? 6 : floorCount);
        building.setRemark(MapUtil.getStr(body, "remark") == null ? "" : MapUtil.getStr(body, "remark"));
        dormBuildingMapper.update(building);
    }

    @Override
    public void delete(Integer id) {
        requireBuilding(id);
        DormBuilding building = dormBuildingMapper.selectById(id);
        if (building == null) {
            throw new BizException("楼栋不存在");
        }
        if (dormBuildingMapper.countRooms(id) > 0) {
            throw new BizException("该楼栋下存在宿舍，无法删除");
        }
        dormBuildingMapper.deleteById(id);
    }
}
