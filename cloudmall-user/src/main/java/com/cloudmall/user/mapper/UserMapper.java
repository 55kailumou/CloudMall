package com.cloudmall.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudmall.user.entity.User;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * 用户持久层 Mapper（通用 CRUD + 自定义 XML 统计查询）
 */
public interface UserMapper extends BaseMapper<User> {

    /**
     * 统计指定时间区间内的新增注册用户数
     */
    long countNewUsersBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
