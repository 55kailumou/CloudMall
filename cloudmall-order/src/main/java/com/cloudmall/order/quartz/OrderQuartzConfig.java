package com.cloudmall.order.quartz;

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
 * Quartz 配置：注册超时关单定时任务（内存 RAMJobStore，每分钟执行一次）。
 */
@Configuration
public class OrderQuartzConfig {

    public static final String GROUP = "order";
    public static final String TIMEOUT_CANCEL_JOB = "orderTimeoutCancelJob";

    @Bean
    public JobDetail orderTimeoutCancelJobDetail() {
        return JobBuilder.newJob(OrderTimeoutCancelJob.class)
                .withIdentity(TIMEOUT_CANCEL_JOB, GROUP)
                .withDescription("超时未支付订单自动关单")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger orderTimeoutCancelTrigger(JobDetail orderTimeoutCancelJobDetail) {
        return TriggerBuilder.newTrigger()
                .withIdentity(TIMEOUT_CANCEL_JOB + "Trigger", GROUP)
                .forJob(orderTimeoutCancelJobDetail)
                .withDescription("每分钟扫描一次超时订单")
                .withSchedule(CronScheduleBuilder.cronSchedule("0 * * * * ?"))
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
