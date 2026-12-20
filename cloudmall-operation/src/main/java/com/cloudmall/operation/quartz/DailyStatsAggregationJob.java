package com.cloudmall.operation.quartz;

import com.cloudmall.operation.service.DailyStatsService;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

import java.time.LocalDate;

/**
 * Quartz 任务：每日凌晨聚合前一天的订单/用户指标，写入 t_daily_stats 快照。
 *
 * <p>每天 00:05 执行一次，由 {@link OperationQuartzConfig} 注册；支持通过后台接口手动触发演示。</p>
 */
@Slf4j
@DisallowConcurrentExecution
public class DailyStatsAggregationJob extends QuartzJobBean {

    @Autowired
    private DailyStatsService dailyStatsService;

    @Override
    protected void executeInternal(JobExecutionContext context) {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        var stats = dailyStatsService.aggregate(yesterday);
        log.info("Quartz 每日经营统计聚合完成 date={}, orderCount={}, paidAmount={}",
                yesterday, stats.getOrderCount(), stats.getPaidAmount());
    }
}
