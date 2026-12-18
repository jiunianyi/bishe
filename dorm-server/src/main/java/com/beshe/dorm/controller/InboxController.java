package com.beshe.dorm.controller;

import com.beshe.dorm.annotation.RequireMenu;
import com.beshe.dorm.common.Result;
import com.beshe.dorm.exception.BizException;
import com.beshe.dorm.service.*;
import com.beshe.dorm.util.UserContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import static com.beshe.dorm.common.Menu.*;

@RestController
@RequestMapping("/api/messages")
@RequireMenu({NOTICES, MY_STAY, TRANSFER, STAY_AUDIT, MY_REPAIRS, WORK_ORDERS, CLASS_REPAIRS, REPAIR_MANAGE})
public class InboxController {
    private final NoticeService notices;
    private final StayService stays;
    private final RepairService repairs;
    private final JdbcTemplate db;

    public InboxController(NoticeService notices, StayService stays, RepairService repairs, JdbcTemplate db) {
        this.notices = notices;
        this.stays = stays;
        this.repairs = repairs;
        this.db = db;
    }

    public record Item(String key, String category, String title, String time, String path, boolean read) {}

    private static String time(Map<String,Object> row) {
        for (String field : List.of("acceptTime", "finishTime", "assignTime", "auditTime", "createTime")) {
            Object date = row.get(field);
            if (date instanceof java.time.LocalDateTime t) return t.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            if (date instanceof Date d) return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(d);
            if (date != null) return date.toString().replace('T', ' ');
        }
        return "";
    }

    // 每次按现有业务权限重新查询，已读表不保留消息内容。
    private List<Item> visible() {
        List<Item> items = new ArrayList<>();
        if (UserContext.has(NOTICES)) {
            for (var n : notices.page(1, 50, null, null).getList()) {
                items.add(new Item("notice:" + n.get("noticeId"), "公告", n.get("title").toString(), time(n),
                        "/notice/list?noticeId=" + n.get("noticeId"), false));
            }
        }
        if (UserContext.has(MY_STAY) || UserContext.has(TRANSFER)) {
            for (var a : stays.myApplies()) {
                if (a.get("auditTime") == null) continue;
                items.add(new Item("stay:" + a.get("applyId") + ":" + a.get("status"), "住宿",
                        a.get("typeText") + "申请 · " + a.get("statusText") + " " + a.getOrDefault("auditRemark", ""),
                        time(a), UserContext.has(MY_STAY) ? "/stay/my" : "/stay/apply", false));
            }
        }
        if (UserContext.has(STAY_AUDIT)) {
            for (var a : stays.applies(1, 50, null, 0).getList()) {
                items.add(new Item("audit:" + a.get("applyId"), "住宿", a.get("studentName") + " · "
                        + a.get("typeText") + "申请待审核", time(a), "/stay/audit", false));
            }
        }
        String repairPath = UserContext.has(MY_REPAIRS) ? "/repair/my"
                : UserContext.has(WORK_ORDERS) ? "/repair/worker"
                : UserContext.has(CLASS_REPAIRS) ? "/repair/list"
                : UserContext.has(REPAIR_MANAGE) ? "/repair/manage" : null;
        if (repairPath != null) addOrders(items, repairs.recentActivity(), repairPath);
        return items.stream().sorted(Comparator.comparing(Item::time).reversed()).limit(100).toList();
    }

    private void addOrders(List<Item> items, List<Map<String,Object>> rows, String path) {
        for (var r : rows) {
            items.add(new Item("repair:" + r.get("orderId") + ":" + r.get("status"), "报修",
                    r.get("faultType") + " · " + r.get("statusText") + " " + r.get("orderNo"), time(r), path, false));
        }
    }

    @GetMapping
    public Result<List<Item>> list() {
        var items = visible();
        if (items.isEmpty()) return Result.ok(items);
        var params = new ArrayList<Object>();
        params.add(UserContext.userId());
        items.forEach(i -> params.add(i.key()));
        String marks = String.join(",", Collections.nCopies(items.size(), "?"));
        var read = new HashSet<>(db.queryForList("SELECT event_key FROM message_read WHERE user_id=? AND event_key IN ("
                + marks + ")", String.class, params.toArray()));
        return Result.ok(items.stream().map(i -> new Item(i.key(), i.category(), i.title(), i.time(), i.path(),
                read.contains(i.key()))).toList());
    }

    @PostMapping("/read")
    public Result<Void> read(@RequestBody List<String> keys) {
        if (keys.isEmpty() || keys.size() > 100) throw new BizException(400, "请选择消息");
        if (!visible().stream().map(Item::key).toList().containsAll(keys)) {
            throw new BizException(403, "消息已失效或无权限，请刷新");
        }
        db.batchUpdate("INSERT IGNORE INTO message_read (user_id,event_key) VALUES (?,?)",
                keys.stream().map(key -> new Object[]{UserContext.userId(), key}).toList());
        return Result.ok();
    }
}
