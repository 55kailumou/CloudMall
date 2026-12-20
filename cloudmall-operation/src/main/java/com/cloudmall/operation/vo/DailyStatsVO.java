package com.cloudmall.operation.vo;

import com.cloudmall.operation.entity.DailyStats;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 每日经营统计视图对象（ECharts 趋势图数据项）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DailyStatsVO {

    private LocalDate statDate;
    private Long orderCount;
    private BigDecimal paidAmount;
    private Long newUserCount;
    private Long canceledCount;
    private LocalDateTime updateTime;

    public static DailyStatsVO fromEntity(DailyStats stats) {
        if (stats == null) {
            return null;
        }
        return new DailyStatsVO(stats.getStatDate(), stats.getOrderCount(), stats.getPaidAmount(),
                stats.getNewUserCount(), stats.getCanceledCount(), stats.getUpdateTime());
    }
}
