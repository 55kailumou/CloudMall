package com.cloudmall.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudmall.order.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 订单主表 Mapper（含经营统计自定义 SQL）
 */
@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    /**
     * 统计某日订单量（按下单时间）
     */
    long countByCreateDate(@Param("date") LocalDate date);

    /**
     * 统计某日已支付销售额（按支付时间）
     */
    BigDecimal sumPaidAmountByPayDate(@Param("date") LocalDate date);

    /**
     * 统计某日取消订单数（按下单时间）
     */
    long countCanceledByCreateDate(@Param("date") LocalDate date);

    /**
     * 按状态分组统计全量订单数量，用于 ECharts 订单状态分布图
     */
    List<Map<String, Object>> countGroupByStatus();
}
