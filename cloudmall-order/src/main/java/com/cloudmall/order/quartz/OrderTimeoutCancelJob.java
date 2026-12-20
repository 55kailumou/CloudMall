package com.cloudmall.order.quartz;

import com.cloudmall.order.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

/**
 * Quartz 任务：扫描超时未支付订单并自动关单（回滚库存 + 返还优惠券）。
 *
 * <p>每 1 分钟执行一次，由 {@link OrderQuartzConfig} 注册。</p>
 */
@Slf4j
@DisallowConcurrentExecution
public class OrderTimeoutCancelJob extends QuartzJobBean {

    @Autowired
    private OrderService orderService;

    @Override
    protected void executeInternal(JobExecutionContext context) {
        int canceled = orderService.cancelTimeoutOrders();
        log.info("Quartz 超时关单任务执行完成，关闭 {} 笔订单", canceled);
    }
}
