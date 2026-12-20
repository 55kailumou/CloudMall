package com.cloudmall.operation.service;

import com.cloudmall.operation.vo.DailyStatsVO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 每日经营统计数据服务
 */
public interface DailyStatsService {

    /**
     * 聚合指定日期数据并写入 t_daily_stats（跨服务读取失败时降级为 0）
     */
    DailyStatsVO aggregate(LocalDate date);

    /** 查询最近 N 天统计数据 */
    List<DailyStatsVO> listRecent(int days);

    /** 查询指定日期统计数据（无记录时实时聚合但不落库） */
    DailyStatsVO getByDate(LocalDate date);

    /** 后台数据大屏聚合数据 */
    Map<String, Object> dashboard();
}
