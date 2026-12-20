package com.cloudmall.operation.quartz;

import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.boot.autoconfigure.quartz.SchedulerFactoryBeanCustomizer;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Quartz 配置：注册每日经营统计聚合定时任务（内存 RAMJobStore）。
 */
@Configuration
public class OperationQuartzConfig {

    public static final String GROUP = "operation";
    public static final String DAILY_STATS_JOB = "dailyStatsAggregationJob";

    @Bean
    public JobDetail dailyStatsJobDetail() {
        return JobBuilder.newJob(DailyStatsAggregationJob.class)
                .withIdentity(DAILY_STATS_JOB, GROUP)
                .withDescription("每日经营数据聚合快照")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger dailyStatsTrigger(JobDetail dailyStatsJobDetail) {
        return TriggerBuilder.newTrigger()
                .withIdentity(DAILY_STATS_JOB + "Trigger", GROUP)
                .forJob(dailyStatsJobDetail)
                .withDescription("每天 00:05 聚合前一日经营数据")
                .withSchedule(CronScheduleBuilder.cronSchedule("0 5 0 * * ?"))
                .build();
    }

    /**
     * 让 Boot 自动装配的 SchedulerFactoryBean 使用支持依赖注入的 JobFactory。
     */
    @Bean
    public SchedulerFactoryBeanCustomizer autowiringJobFactoryCustomizer(ApplicationContext applicationContext) {
        return schedulerFactoryBean ->
                schedulerFactoryBean.setJobFactory(new AutowiringSpringBeanJobFactory(applicationContext));
    }
}
