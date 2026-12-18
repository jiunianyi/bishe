package com.beshe.dorm.mapper;

import com.beshe.dorm.entity.Notice;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

@Mapper
public interface NoticeMapper {

    int insert(Notice notice);

    Notice selectById(Integer noticeId);

    List<Map<String, Object>> selectPage(Map<String, Object> params);

    long countPage(Map<String, Object> params);

    int deleteById(Integer noticeId);
}
