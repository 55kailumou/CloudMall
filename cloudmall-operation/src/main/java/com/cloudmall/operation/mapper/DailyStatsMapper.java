package com.cloudmall.operation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudmall.operation.entity.DailyStats;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * 每日经营统计 Mapper
 */
@Mapper
public interface DailyStatsMapper extends BaseMapper<DailyStats> {

    /**
     * 按统计日期 upsert（唯一键 uk_stat_date）
     */
    int upsert(@Param("stats") DailyStats stats);

    /**
     * 查询最近 N 天统计数据（按日期升序）
     */
    List<DailyStats> selectRecent(@Param("days") int days);

    /**
     * 查询指定日期统计数据
     */
    DailyStats selectByStatDate(@Param("statDate") LocalDate statDate);
}
