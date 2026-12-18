package com.beshe.dorm.service.impl;

import com.beshe.dorm.common.Dicts;
import com.beshe.dorm.common.MapUtil;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.entity.RepairLog;
import com.beshe.dorm.entity.RepairOrder;
import com.beshe.dorm.entity.StudentInfo;
import com.beshe.dorm.entity.SysUser;
import com.beshe.dorm.entity.DormRoom;
import com.beshe.dorm.exception.BizException;
import com.beshe.dorm.mapper.DormRoomMapper;
import com.beshe.dorm.mapper.RepairLogMapper;
import com.beshe.dorm.mapper.RepairOrderMapper;
import com.beshe.dorm.mapper.StudentInfoMapper;
import com.beshe.dorm.mapper.SysUserMapper;
import com.beshe.dorm.service.RepairService;
import com.beshe.dorm.common.Menu;
import com.beshe.dorm.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Service
public class RepairServiceImpl implements RepairService {

    // 已有图片使用纯 UUID。新图片带上传者 ID，提交工单时核验。
    private static final Pattern IMAGE = Pattern.compile(
            "/uploads/[0-9]{4}/[0-9]{2}/(?:([0-9]+)-)?[0-9a-f]{32}[.](?:jpg|jpeg|png|gif|webp)");

    private Path imagePath(String url, Integer uploader) {
        var match = IMAGE.matcher(url == null ? "" : url);
        if (!match.matches() || (uploader != null && !uploader.toString().equals(match.group(1)))) {
            throw new BizException(400, "图片无效，请重新上传");
        }
        Path path = Path.of(System.getProperty("user.dir"), url.substring(1));
        if (!Files.isRegularFile(path)) throw new BizException(404, "图片不存在");
        return path;
    }

    @Override
    public Path image(Integer id) {
        RepairOrder order = repairOrderMapper.selectById(id);
        if (order == null) throw new BizException(404, "工单不存在");
        checkAccess(order);
        return imagePath(order.getImage(), null);
    }

    @Autowired
    private RepairOrderMapper repairOrderMapper;

    @Autowired
    private RepairLogMapper repairLogMapper;

    @Autowired
    private StudentInfoMapper studentInfoMapper;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private DormRoomMapper dormRoomMapper;

    @Override
    @Transactional
    public Map<String, Object> create(Map<String, Object> body) {
        String faultType = MapUtil.getStr(body, "faultType");
        String description = MapUtil.getStr(body, "description");
        if (faultType == null) {
            throw new BizException(400, "请选择故障类型");
        }
        if (!Dicts.validFaultType(faultType)) {
            throw new BizException(400, "故障类型不合法");
        }
        if (description == null) {
            throw new BizException(400, "请填写故障描述");
        }
        UserContext.LoginUser u = UserContext.get();
        StudentInfo student = studentInfoMapper.selectByUserId(u.getUserId());
        if (student == null) {
            throw new BizException("未找到学生信息");
        }
        if (student.getRoomId() == null) {
            throw new BizException("未入住宿舍");
        }
        String orderNo = "RO" + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date())
                + String.format("%03d", new Random().nextInt(1000));
        RepairOrder order = new RepairOrder();
        order.setOrderNo(orderNo);
        order.setUserId(u.getUserId());
        order.setRoomId(student.getRoomId());
        order.setFaultType(faultType);
        order.setDescription(description);
        String image = MapUtil.getStr(body, "image");
        if (image != null) imagePath(image, u.getUserId());
        order.setImage(image == null ? "" : image);
        order.setStatus(0);
        order.setAuditRemark("");
        order.setRepairResult("");
        order.setMaterial("");
        repairOrderMapper.insert(order);
        addLog(order.getOrderId(), "提交报修", description);
        Map<String, Object> result = new HashMap<>();
        result.put("orderId", order.getOrderId());
        result.put("orderNo", order.getOrderNo());
        result.put("status", order.getStatus());
        return result;
    }

    @Override
    public PageResult<Map<String, Object>> my(int pageNum, int pageSize, Integer status) {
        Map<String, Object> params = new HashMap<>();
        params.put("userId", UserContext.userId());
        params.put("status", status);
        params.put("offset", (pageNum - 1) * pageSize);
        params.put("size", pageSize);
        List<Map<String, Object>> list = repairOrderMapper.selectByUser(params);
        long total = repairOrderMapper.countByUser(params);
        enrichStatus(list);
        return new PageResult<>(list, total);
    }

    @Override
    public PageResult<Map<String, Object>> page(int pageNum, int pageSize, Integer status, String faultType,
                                                String roomNo, String orderNo) {
        Map<String, Object> params = new HashMap<>();
        params.put("status", status);
        params.put("faultType", faultType);
        params.put("roomNo", roomNo);
        params.put("orderNo", orderNo);
        params.put("dormBuildingId", UserContext.dormBuildingId());
        List<String> classes = UserContext.counselorClasses();
        if (classes != null) {
            params.put("scoped", true);
            params.put("classNames", classes);
        } else {
            params.put("scoped", false);
        }
        params.put("offset", (pageNum - 1) * pageSize);
        params.put("size", pageSize);
        List<Map<String, Object>> list = repairOrderMapper.selectPage(params);
        long total = repairOrderMapper.countPage(params);
        enrichStatus(list);
        return new PageResult<>(list, total);
    }

    @Override
    public PageResult<Map<String, Object>> worker(int pageNum, int pageSize, Integer status) {
        Map<String, Object> params = new HashMap<>();
        params.put("repairUserId", UserContext.userId());
        params.put("status", status);
        params.put("offset", (pageNum - 1) * pageSize);
        params.put("size", pageSize);
        List<Map<String, Object>> list = repairOrderMapper.selectByWorker(params);
        long total = repairOrderMapper.countByWorker(params);
        enrichStatus(list);
        return new PageResult<>(list, total);
    }

    @Override
    public List<Map<String, Object>> recentActivity() {
        Map<String, Object> params = new HashMap<>();
        switch (UserContext.get().getRoleId()) {
            case 1 -> {
                UserContext.require(Menu.MY_REPAIRS);
                params.put("userId", UserContext.userId());
            }
            case 2, 5 -> {
                UserContext.require(Menu.REPAIR_MANAGE);
                params.put("dormBuildingId", UserContext.dormBuildingId());
            }
            case 3 -> {
                UserContext.require(Menu.CLASS_REPAIRS);
                params.put("scoped", true);
                params.put("classNames", UserContext.counselorClasses());
            }
            case 4 -> {
                UserContext.require(Menu.WORK_ORDERS);
                params.put("repairUserId", UserContext.userId());
            }
            default -> throw new BizException(403, "无权限查看工单");
        }
        var rows = repairOrderMapper.recentActivity(params);
        enrichStatus(rows);
        return rows;
    }

    @Override
    public Map<String, Object> detail(Integer id) {
        RepairOrder order = repairOrderMapper.selectById(id);
        if (order == null) {
            throw new BizException("工单不存在");
        }
        checkAccess(order);
        Map<String, Object> detail = repairOrderMapper.selectDetailById(id);
        detail.put("statusText", Dicts.repairStatusText(order.getStatus()));
        detail.put("logs", repairLogMapper.selectByOrderId(id));
        return detail;
    }

    @Override
    @Transactional
    public void audit(Integer id, Boolean pass, String remark) {
        RepairOrder order = repairOrderMapper.selectById(id);
        if (order == null) {
            throw new BizException("工单不存在");
        }
        checkBuildingAccess(order);
        if (order.getStatus() != 0) {
            throw new BizException("当前状态不允许审核");
        }
        if (remark == null) {
            remark = "";
        }
        int newStatus = Boolean.TRUE.equals(pass) ? 1 : 5;
        repairOrderMapper.updateAudit(id, newStatus, remark, new Date());
        addLog(id, newStatus == 1 ? "审核通过" : "审核驳回", remark);
    }

    @Override
    @Transactional
    public void assign(Integer id, Integer repairUserId) {
        RepairOrder order = repairOrderMapper.selectById(id);
        if (order == null) {
            throw new BizException("工单不存在");
        }
        checkBuildingAccess(order);
        if (order.getStatus() != 1) {
            throw new BizException("当前状态不允许派单");
        }
        if (repairUserId == null) {
            throw new BizException(400, "请选择维修人员");
        }
        SysUser worker = sysUserMapper.selectById(repairUserId);
        if (worker == null || worker.getRoleId() == null || worker.getRoleId() != 4
                || worker.getStatus() == null || worker.getStatus() != 1) {
            throw new BizException("维修人员不存在或不可用");
        }
        repairOrderMapper.updateAssign(id, repairUserId, new Date());
        addLog(id, "派单", "分配给" + worker.getRealName());
    }

    @Override
    @Transactional
    public void start(Integer id) {
        RepairOrder order = repairOrderMapper.selectById(id);
        if (order == null) {
            throw new BizException("工单不存在");
        }
        if (order.getRepairUserId() == null || !order.getRepairUserId().equals(UserContext.userId())) {
            throw new BizException(403, "只能操作派给自己的工单");
        }
        if (order.getStatus() != 2) {
            throw new BizException("当前状态不允许开始维修");
        }
        addLog(id, "开始维修", "");
    }

    @Override
    @Transactional
    public void finish(Integer id, String repairResult, String material) {
        if (repairResult == null) {
            throw new BizException(400, "维修结果不能为空");
        }
        RepairOrder order = repairOrderMapper.selectById(id);
        if (order == null) {
            throw new BizException("工单不存在");
        }
        if (order.getRepairUserId() == null || !order.getRepairUserId().equals(UserContext.userId())) {
            throw new BizException(403, "只能操作派给自己的工单");
        }
        if (order.getStatus() != 2) {
            throw new BizException("当前状态不允许提交完成");
        }
        repairOrderMapper.updateFinish(id, repairResult, material == null ? "" : material, new Date());
        addLog(id, "维修完成", repairResult);
    }

    @Override
    @Transactional
    public void accept(Integer id) {
        RepairOrder order = repairOrderMapper.selectById(id);
        if (order == null) {
            throw new BizException("工单不存在");
        }
        if (!order.getUserId().equals(UserContext.userId())) {
            throw new BizException(403, "只能验收本人提交的工单");
        }
        if (order.getStatus() != 3) {
            throw new BizException("当前状态不允许验收");
        }
        repairOrderMapper.updateAccept(id, new Date());
        addLog(id, "验收通过", "");
    }

    @Override
    public List<Map<String, Object>> logs(Integer id) {
        RepairOrder order = repairOrderMapper.selectById(id);
        if (order == null) {
            throw new BizException("工单不存在");
        }
        checkAccess(order);
        return repairLogMapper.selectByOrderId(id);
    }

    private void checkAccess(RepairOrder order) {
        UserContext.LoginUser u = UserContext.get();
        int role = u.getRoleId();
        if (role == 5) {
            return;
        }
        if (role == 2) {
            Integer ownBuildingId = UserContext.dormBuildingId();
            if (ownBuildingId == null || ownBuildingId.equals(buildingIdOfOrder(order))) {
                return;
            }
            throw new BizException(403, "无权查看该工单");
        }
        if (role == 1) {
            if (order.getUserId().equals(u.getUserId())) {
                return;
            }
            throw new BizException(403, "无权查看该工单");
        }
        if (role == 4) {
            if (order.getRepairUserId() != null && order.getRepairUserId().equals(u.getUserId())) {
                return;
            }
            throw new BizException(403, "无权查看该工单");
        }
        if (role == 3) {
            List<String> classes = UserContext.counselorClasses();
            if (classes != null && !classes.isEmpty()) {
                StudentInfo si = studentInfoMapper.selectByUserId(order.getUserId());
                if (si != null && classes.contains(si.getClassName())) {
                    return;
                }
            }
            throw new BizException(403, "无权查看该工单");
        }
        throw new BizException(403, "无权查看该工单");
    }

    private void checkBuildingAccess(RepairOrder order) {
        Integer ownBuildingId = UserContext.dormBuildingId();
        if (ownBuildingId != null && !ownBuildingId.equals(buildingIdOfOrder(order))) {
            throw new BizException("无权操作其他楼栋");
        }
    }

    private Integer buildingIdOfOrder(RepairOrder order) {
        DormRoom room = dormRoomMapper.selectById(order.getRoomId());
        return room == null ? null : room.getBuildingId();
    }

    private void addLog(Integer orderId, String action, String remark) {
        UserContext.LoginUser u = UserContext.get();
        RepairLog log = new RepairLog();
        log.setOrderId(orderId);
        log.setOperatorId(u == null ? null : u.getUserId());
        log.setOperatorName(u == null ? "" : u.getRealName());
        log.setAction(action);
        log.setRemark(remark == null ? "" : remark);
        repairLogMapper.insert(log);
    }

    private void enrichStatus(List<Map<String, Object>> rows) {
        for (Map<String, Object> row : rows) {
            Object st = row.get("status");
            row.put("statusText", Dicts.repairStatusText(st instanceof Number n ? n.intValue() : null));
        }
    }
}
