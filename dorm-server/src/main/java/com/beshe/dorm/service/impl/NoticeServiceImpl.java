package com.beshe.dorm.service.impl;

import com.beshe.dorm.common.Dicts;
import com.beshe.dorm.common.MapUtil;
import com.beshe.dorm.common.PageResult;
import com.beshe.dorm.entity.Notice;
import com.beshe.dorm.exception.BizException;
import com.beshe.dorm.mapper.NoticeMapper;
import com.beshe.dorm.service.NoticeService;
import com.beshe.dorm.util.UserContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class NoticeServiceImpl implements NoticeService {

    @Autowired
    private NoticeMapper noticeMapper;

    @Override
    public PageResult<Map<String, Object>> page(int pageNum, int pageSize, String keyword, Integer excludeId) {
        UserContext.LoginUser u = UserContext.get();
        Map<String, Object> params = new HashMap<>();
        params.put("role", String.valueOf(u.getRoleId()));
        params.put("keyword", keyword == null ? "" : keyword.trim());
        params.put("excludeId", excludeId);
        return queryPage(params, pageNum, pageSize);
    }

    @Override
    public PageResult<Map<String, Object>> published(int pageNum, int pageSize) {
        Map<String, Object> params = new HashMap<>();
        params.put("published", true);
        if (UserContext.get().getRoleId() != 5) params.put("publisherId", UserContext.userId());
        return queryPage(params, pageNum, pageSize);
    }

    private PageResult<Map<String, Object>> queryPage(Map<String, Object> params, int pageNum, int pageSize) {
        params.put("offset", (pageNum - 1) * pageSize);
        params.put("size", pageSize);
        List<Map<String, Object>> list = noticeMapper.selectPage(params);
        long total = noticeMapper.countPage(params);
        for (Map<String, Object> row : list) {
            Object target = row.get("targetRole");
            row.put("targetRoleText", Dicts.noticeTargetText(target == null ? "" : String.valueOf(target)));
        }
        return new PageResult<>(list, total);
    }

    @Override
    public Map<String, Object> detail(Integer id) {
        Notice notice = noticeMapper.selectById(id);
        if (notice == null) {
            throw new BizException("通知不存在");
        }
        if (!"ALL".equals(notice.getTargetRole())
                && !String.valueOf(UserContext.get().getRoleId()).equals(notice.getTargetRole())
                && !UserContext.userId().equals(notice.getPublisherId()) && UserContext.get().getRoleId() != 5) {
            throw new BizException(403, "无权查看该公告");
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("noticeId", notice.getNoticeId());
        map.put("title", notice.getTitle());
        map.put("content", notice.getContent());
        map.put("publisherId", notice.getPublisherId());
        map.put("publisherName", notice.getPublisherName());
        map.put("targetRole", notice.getTargetRole());
        map.put("targetRoleText", Dicts.noticeTargetText(notice.getTargetRole()));
        map.put("createTime", notice.getCreateTime());
        return map;
    }

    @Override
    public void create(Map<String, Object> body) {
        String title = MapUtil.getStr(body, "title");
        String content = MapUtil.getStr(body, "content");
        String targetRole = MapUtil.getStr(body, "targetRole");
        if (title == null) {
            throw new BizException(400, "标题不能为空");
        }
        if (content == null) {
            throw new BizException(400, "内容不能为空");
        }
        if (targetRole == null) {
            targetRole = "ALL";
        }
        if (!Dicts.validNoticeTarget(targetRole)) {
            throw new BizException(400, "发布范围不合法");
        }
        UserContext.LoginUser u = UserContext.get();
        Notice notice = new Notice();
        notice.setTitle(title);
        notice.setContent(content);
        notice.setPublisherId(u.getUserId());
        notice.setPublisherName(u.getRealName());
        notice.setTargetRole(targetRole);
        noticeMapper.insert(notice);
    }

    @Override
    public void delete(Integer id) {
        Notice notice = noticeMapper.selectById(id);
        if (notice == null) {
            throw new BizException("通知不存在");
        }
        UserContext.LoginUser u = UserContext.get();
        if (u.getRoleId() != 5 && !notice.getPublisherId().equals(u.getUserId())) {
            throw new BizException(403, "只能删除本人发布的通知");
        }
        noticeMapper.deleteById(id);
    }
}
