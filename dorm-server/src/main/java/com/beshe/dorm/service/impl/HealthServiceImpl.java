package com.beshe.dorm.service.impl;

import com.beshe.dorm.common.MapUtil;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.entity.DormRoom;
import com.beshe.dorm.entity.HealthRecord;
import com.beshe.dorm.entity.StudentInfo;
import com.beshe.dorm.exception.BizException;
import com.beshe.dorm.mapper.DormRoomMapper;
import com.beshe.dorm.mapper.HealthRecordMapper;
import com.beshe.dorm.mapper.StudentInfoMapper;
import com.beshe.dorm.service.HealthService;
import com.beshe.dorm.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class HealthServiceImpl implements HealthService {

    private static final String[] DATE_PATTERNS = {
            "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd"
    };

    @Autowired
    private HealthRecordMapper healthRecordMapper;

    @Autowired
    private DormRoomMapper dormRoomMapper;

    @Autowired
    private StudentInfoMapper studentInfoMapper;

    @Override
    public void create(Map<String, Object> body) {
        Integer roomId = MapUtil.getInt(body, "roomId");
        if (roomId == null) {
            throw new BizException(400, "请选择宿舍");
        }
        DormRoom room = dormRoomMapper.selectById(roomId);
        if (room == null) {
            throw new BizException("宿舍不存在");
        }
        Integer ownBuildingId = UserContext.dormBuildingId();
        if (ownBuildingId != null && !ownBuildingId.equals(room.getBuildingId())) {
            throw new BizException("无权操作其他楼栋");
        }
        BigDecimal score = MapUtil.getDecimal(body, "score");
        if (score == null) {
            throw new BizException(400, "评分不能为空");
        }
        if (score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(new BigDecimal("100")) > 0) {
            throw new BizException(400, "评分必须在0-100之间");
        }
        Date checkTime = parseDate(MapUtil.getStr(body, "checkTime"));
        HealthRecord record = new HealthRecord();
        record.setRoomId(roomId);
        record.setCheckerId(UserContext.userId());
        record.setScore(score);
        record.setRemark(MapUtil.getStr(body, "remark") == null ? "" : MapUtil.getStr(body, "remark"));
        record.setCheckTime(checkTime);
        healthRecordMapper.insert(record);
    }

    @Override
    public PageResult<Map<String, Object>> page(int pageNum, int pageSize, Integer buildingId, Integer roomId,
                                                String startDate, String endDate) {
        Map<String, Object> params = new HashMap<>();
        params.put("buildingId", buildingId);
        params.put("roomId", roomId);
        params.put("startDate", parseDay(startDate, true));
        params.put("endDate", parseDay(endDate, false));
        params.put("dormBuildingId", UserContext.dormBuildingId());
        UserContext.LoginUser u = UserContext.get();
        if (u.getRoleId() == 1) {
            StudentInfo student = studentInfoMapper.selectByUserId(u.getUserId());
            if (student == null || student.getRoomId() == null) {
                return new PageResult<>(new ArrayList<>(), 0);
            }
            params.put("roomId", student.getRoomId());
            params.put("scoped", false);
        } else {
            List<String> classes = UserContext.counselorClasses();
            if (classes != null) {
                params.put("scoped", true);
                params.put("roomIds", studentInfoMapper.selectRoomIdsByClassNames(classes));
            } else {
                params.put("scoped", false);
            }
        }
        params.put("offset", (pageNum - 1) * pageSize);
        params.put("size", pageSize);
        List<Map<String, Object>> list = healthRecordMapper.selectPage(params);
        long total = healthRecordMapper.countPage(params);
        return new PageResult<>(list, total);
    }

    @Override
    public Map<String, Object> stats(Integer buildingId, String startDate, String endDate) {
        Map<String, Object> params = new HashMap<>();
        params.put("buildingId", buildingId);
        params.put("startDate", parseDay(startDate, true));
        params.put("endDate", parseDay(endDate, false));
        params.put("dormBuildingId", UserContext.dormBuildingId());
        List<String> classes = UserContext.counselorClasses();
        if (classes != null) {
            params.put("scoped", true);
            params.put("roomIds", studentInfoMapper.selectRoomIdsByClassNames(classes));
        } else {
            params.put("scoped", false);
        }

        Map<String, Object> overall = healthRecordMapper.selectOverallStats(params);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalCount", overall == null ? 0 : overall.get("totalCount"));
        data.put("avgScore", overall == null ? null : overall.get("avgScore"));
        data.put("excellentCount", overall == null || overall.get("excellentCount") == null
                ? 0 : overall.get("excellentCount"));
        data.put("badCount", overall == null || overall.get("badCount") == null
                ? 0 : overall.get("badCount"));
        data.put("buildingStats", healthRecordMapper.selectBuildingStats(params));
        data.put("trend", buildTrend(params));
        return data;
    }

    private List<Map<String, Object>> buildTrend(Map<String, Object> baseParams) {
        LocalDate now = LocalDate.now();
        List<String> months = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            months.add(now.minusMonths(i).format(DateTimeFormatter.ofPattern("yyyy-MM")));
        }
        LocalDate firstDay = now.minusMonths(5).withDayOfMonth(1);
        Date startDate = Date.from(firstDay.atStartOfDay(ZoneId.systemDefault()).toInstant());

        Map<String, Object> params = new HashMap<>(baseParams);
        params.put("startDate", startDate);
        List<Map<String, Object>> rows = healthRecordMapper.selectTrend(params);
        Map<String, Object> byMonth = new HashMap<>();
        for (Map<String, Object> row : rows) {
            byMonth.put(String.valueOf(row.get("month")), row.get("avgScore"));
        }
        List<Map<String, Object>> trend = new ArrayList<>();
        for (String m : months) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("month", m);
            entry.put("avgScore", byMonth.get(m));
            trend.add(entry);
        }
        return trend;
    }

    private Date parseDate(String text) {
        if (text == null || text.trim().isEmpty()) {
            return new Date();
        }
        for (String pattern : DATE_PATTERNS) {
            SimpleDateFormat sdf = new SimpleDateFormat(pattern);
            sdf.setLenient(false);
            try {
                return sdf.parse(text.trim());
            } catch (ParseException ignored) {
                // try next pattern
            }
        }
        throw new BizException(400, "检查时间格式不正确");
    }

    private Date parseDay(String text, boolean startOfDay) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        sdf.setLenient(false);
        try {
            Date d = sdf.parse(text.trim());
            if (!startOfDay) {
                return new Date(d.getTime() + 24L * 3600 * 1000 - 1);
            }
            return d;
        } catch (ParseException e) {
            throw new BizException(400, "日期格式不正确");
        }
    }
}
