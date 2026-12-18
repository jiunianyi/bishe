package com.beshe.dorm.service.impl;

import com.beshe.dorm.common.Dicts;
import com.beshe.dorm.mapper.StatsMapper;
import com.beshe.dorm.service.StatsService;
import com.beshe.dorm.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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
public class StatsServiceImpl implements StatsService {

    @Autowired
    private StatsMapper statsMapper;

    @Override
    public Map<String, Object> overview() {
        Integer buildingId = UserContext.dormBuildingId();
        if (buildingId != null) {
            return statsMapper.selectOverviewBuilding(buildingId);
        }
        List<String> classes = UserContext.counselorClasses();
        if (classes == null) {
            return statsMapper.selectOverviewAll();
        }
        if (classes.isEmpty()) {
            Map<String, Object> zero = new LinkedHashMap<>();
            zero.put("buildingCount", 0L);
            zero.put("roomCount", 0L);
            zero.put("studentCount", 0L);
            zero.put("occupiedCount", 0L);
            zero.put("repairTotal", 0L);
            zero.put("repairPending", 0L);
            zero.put("healthAvg", null);
            zero.put("noticeCount", 0L);
            return zero;
        }
        return statsMapper.selectOverviewScoped(classes);
    }

    @Override
    public List<Map<String, Object>> occupancy() {
        List<Map<String, Object>> rows;
        Integer buildingId = UserContext.dormBuildingId();
        if (buildingId != null) {
            rows = statsMapper.selectOccupancyBuilding(buildingId);
        } else {
            List<String> classes = UserContext.counselorClasses();
            if (classes == null) {
                rows = statsMapper.selectOccupancyAll();
            } else if (classes.isEmpty()) {
                rows = new ArrayList<>();
            } else {
                rows = statsMapper.selectOccupancyScoped(classes);
            }
        }
        for (Map<String, Object> row : rows) {
            double bed = row.get("bedCount") == null ? 0 : ((Number) row.get("bedCount")).doubleValue();
            double used = row.get("usedBeds") == null ? 0 : ((Number) row.get("usedBeds")).doubleValue();
            row.put("rate", bed > 0 ? Math.round(used * 1000.0 / bed) / 10.0 : 0.0);
        }
        return rows;
    }

    @Override
    public List<Map<String, Object>> classDistribution() {
        Map<String, Object> params = new HashMap<>();
        params.put("dormBuildingId", UserContext.dormBuildingId());
        List<String> classes = UserContext.counselorClasses();
        if (classes == null) {
            params.put("scoped", false);
        } else if (classes.isEmpty()) {
            return new ArrayList<>();
        } else {
            params.put("scoped", true);
            params.put("classNames", classes);
        }
        return statsMapper.selectClassDistribution(params);
    }

    @Override
    public List<Map<String, Object>> repairType() {
        List<String> classes = UserContext.counselorClasses();
        List<Map<String, Object>> rows;
        if (classes == null) {
            Map<String, Object> params = new HashMap<>();
            params.put("scoped", false);
            params.put("dormBuildingId", UserContext.dormBuildingId());
            rows = statsMapper.selectRepairType(params);
        } else if (classes.isEmpty()) {
            rows = new ArrayList<>();
        } else {
            Map<String, Object> params = new HashMap<>();
            params.put("scoped", true);
            params.put("classNames", classes);
            params.put("dormBuildingId", UserContext.dormBuildingId());
            rows = statsMapper.selectRepairType(params);
        }
        Map<String, Object> byName = new HashMap<>();
        for (Map<String, Object> row : rows) {
            byName.put(String.valueOf(row.get("name")), row.get("value"));
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (String type : Dicts.FAULT_TYPES) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("name", type);
            entry.put("value", byName.getOrDefault(type, 0L));
            result.add(entry);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> repairStatus() {
        List<String> classes = UserContext.counselorClasses();
        Map<Integer, Object> byStatus = new HashMap<>();
        if (classes == null || !classes.isEmpty()) {
            Map<String, Object> params = new HashMap<>();
            params.put("dormBuildingId", UserContext.dormBuildingId());
            if (classes == null) {
                params.put("scoped", false);
            } else {
                params.put("scoped", true);
                params.put("classNames", classes);
            }
            for (Map<String, Object> row : statsMapper.selectRepairStatus(params)) {
                Object st = row.get("status");
                if (st instanceof Number n) {
                    byStatus.put(n.intValue(), row.get("value"));
                }
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i <= 5; i++) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("name", Dicts.repairStatusText(i));
            entry.put("value", byStatus.getOrDefault(i, 0L));
            result.add(entry);
        }
        return result;
    }

    @Override
    public Map<String, Object> repairEfficiency() {
        List<String> classes = UserContext.counselorClasses();
        Map<String, Object> row = null;
        if (classes == null || !classes.isEmpty()) {
            Map<String, Object> params = new HashMap<>();
            params.put("dormBuildingId", UserContext.dormBuildingId());
            if (classes == null) {
                params.put("scoped", false);
            } else {
                params.put("scoped", true);
                params.put("classNames", classes);
            }
            row = statsMapper.selectRepairEfficiency(params);
        }
        long total = row == null || row.get("repairTotal") == null
                ? 0 : ((Number) row.get("repairTotal")).longValue();
        long completed = row == null || row.get("completedCount") == null
                ? 0 : ((Number) row.get("completedCount")).longValue();
        Object avgSeconds = row == null ? null : row.get("avgSeconds");
        double finishRate = total > 0 ? Math.round(completed * 1000.0 / total) / 10.0 : 0.0;
        double avgHandleHours = avgSeconds == null
                ? 0.0 : Math.round(((Number) avgSeconds).doubleValue() * 10.0 / 3600.0) / 10.0;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("repairTotal", total);
        result.put("completedCount", completed);
        result.put("finishRate", finishRate);
        result.put("avgHandleHours", avgHandleHours);
        return result;
    }

    @Override
    public List<Map<String, Object>> healthTrend() {
        LocalDate now = LocalDate.now();
        List<String> months = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            months.add(now.minusMonths(i).format(DateTimeFormatter.ofPattern("yyyy-MM")));
        }
        Map<String, Object> byMonth = new HashMap<>();
        List<String> classes = UserContext.counselorClasses();
        if (classes == null || !classes.isEmpty()) {
            LocalDate firstDay = now.minusMonths(5).withDayOfMonth(1);
            Date startDate = Date.from(firstDay.atStartOfDay(ZoneId.systemDefault()).toInstant());
            Map<String, Object> params = new HashMap<>();
            params.put("startDate", startDate);
            params.put("dormBuildingId", UserContext.dormBuildingId());
            if (classes == null) {
                params.put("scoped", false);
            } else {
                params.put("scoped", true);
                params.put("classNames", classes);
            }
            for (Map<String, Object> row : statsMapper.selectHealthTrend(params)) {
                byMonth.put(String.valueOf(row.get("month")), row.get("avgScore"));
            }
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
}
