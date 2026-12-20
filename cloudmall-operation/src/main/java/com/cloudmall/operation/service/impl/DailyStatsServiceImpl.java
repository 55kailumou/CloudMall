package com.cloudmall.operation.service.impl;

import com.cloudmall.common.dto.internal.CategorySalesDTO;
import com.cloudmall.common.dto.internal.DailyUserStatsDTO;
import com.cloudmall.common.dto.internal.ProductSimpleDTO;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.operation.entity.DailyStats;
import com.cloudmall.operation.feign.OrderFeignClient;
import com.cloudmall.operation.feign.ProductFeignClient;
import com.cloudmall.operation.feign.UserFeignClient;
import com.cloudmall.operation.mapper.DailyStatsMapper;
import com.cloudmall.operation.service.DailyStatsService;
import com.cloudmall.operation.vo.DailyStatsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 每日经营统计服务实现：跨服务聚合订单/用户指标落库，并对商品图表数据做容错降级。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DailyStatsServiceImpl implements DailyStatsService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    private final DailyStatsMapper dailyStatsMapper;
    private final OrderFeignClient orderFeignClient;
    private final UserFeignClient userFeignClient;
    private final ProductFeignClient productFeignClient;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DailyStatsVO aggregate(LocalDate date) {
        DailyStats stats = buildStats(date);
        dailyStatsMapper.upsert(stats);
        log.info("每日经营统计聚合完成 date={}, orderCount={}, paidAmount={}, newUserCount={}, canceledCount={}",
                date, stats.getOrderCount(), stats.getPaidAmount(), stats.getNewUserCount(), stats.getCanceledCount());
        return DailyStatsVO.fromEntity(stats);
    }

    @Override
    public List<DailyStatsVO> listRecent(int days) {
        int offset = Math.max(days - 1, 0);
        return dailyStatsMapper.selectRecent(offset).stream().map(DailyStatsVO::fromEntity).toList();
    }

    @Override
    public DailyStatsVO getByDate(LocalDate date) {
        DailyStats stats = dailyStatsMapper.selectByStatDate(date);
        if (stats == null) {
            // 当天尚无快照时实时聚合，仅用于展示，不落库
            stats = buildStats(date);
        }
        return DailyStatsVO.fromEntity(stats);
    }

    @Override
    public Map<String, Object> dashboard() {
        Map<String, Object> dashboard = new LinkedHashMap<>();
        dashboard.put("recent", listRecent(7));
        dashboard.put("today", getByDate(LocalDate.now()));
        dashboard.put("categorySales", fetchCategorySales());
        dashboard.put("hotProducts", fetchHotProducts(5));
        return dashboard;
    }

    private DailyStats buildStats(LocalDate date) {
        DailyStats stats = new DailyStats();
        stats.setStatDate(date);
        stats.setOrderCount(0L);
        stats.setPaidAmount(BigDecimal.ZERO);
        stats.setNewUserCount(0L);
        stats.setCanceledCount(0L);
        String dateStr = date.format(DATE_FORMATTER);
        try {
            Map<String, Object> data = unwrap(orderFeignClient.fetchDailyStats(dateStr));
            if (data != null) {
                stats.setOrderCount(toLong(data.get("orderCount")));
                stats.setPaidAmount(toBigDecimal(data.get("paidAmount")));
                stats.setCanceledCount(toLong(data.get("canceledCount")));
            }
        } catch (Exception ex) {
            log.warn("聚合订单服务数据失败，降级为 0，date={}, reason={}", date, ex.getMessage());
        }
        try {
            DailyUserStatsDTO userStats = unwrap(userFeignClient.fetchDailyNewUsers(dateStr));
            if (userStats != null) {
                stats.setNewUserCount(userStats.getNewUserCount());
            }
        } catch (Exception ex) {
            log.warn("聚合用户服务数据失败，降级为 0，date={}, reason={}", date, ex.getMessage());
        }
        stats.setUpdateTime(LocalDateTime.now());
        return stats;
    }

    private List<CategorySalesDTO> fetchCategorySales() {
        try {
            List<CategorySalesDTO> list = unwrap(productFeignClient.fetchCategorySales());
            return list == null ? List.of() : list;
        } catch (Exception ex) {
            log.warn("获取分类销量图表数据失败，降级为空列表，reason={}", ex.getMessage());
            return List.of();
        }
    }

    private List<ProductSimpleDTO> fetchHotProducts(int limit) {
        try {
            List<ProductSimpleDTO> list = unwrap(productFeignClient.fetchTopProducts(limit));
            return list == null ? List.of() : list;
        } catch (Exception ex) {
            log.warn("获取热门商品图表数据失败，降级为空列表，reason={}", ex.getMessage());
            return List.of();
        }
    }

    private <T> T unwrap(Result<T> result) {
        if (result != null && result.getCode() == ErrorCode.SUCCESS.getCode()) {
            return result.getData();
        }
        return null;
    }

    private long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Long.parseLong(text.trim());
            } catch (NumberFormatException ignored) {
                return 0L;
            }
        }
        return 0L;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return new BigDecimal(text.trim());
            } catch (NumberFormatException ignored) {
                return BigDecimal.ZERO;
            }
        }
        return BigDecimal.ZERO;
    }
}
