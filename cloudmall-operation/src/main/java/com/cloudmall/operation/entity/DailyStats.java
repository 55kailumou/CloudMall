package com.cloudmall.operation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 每日经营统计实体（cloudmall_operation.t_daily_stats）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_daily_stats")
public class DailyStats {

    @TableId(type = IdType.AUTO)
    private Long id;
    private LocalDate statDate;
    private Long orderCount;
    private BigDecimal paidAmount;
    private Long newUserCount;
    private Long canceledCount;
    private LocalDateTime updateTime;
}
