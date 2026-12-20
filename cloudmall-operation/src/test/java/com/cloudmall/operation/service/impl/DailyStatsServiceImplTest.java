package com.cloudmall.operation.service.impl;

import com.cloudmall.common.dto.internal.DailyUserStatsDTO;
import com.cloudmall.common.dto.internal.ProductSimpleDTO;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.operation.entity.DailyStats;
import com.cloudmall.operation.feign.OrderFeignClient;
import com.cloudmall.operation.feign.ProductFeignClient;
import com.cloudmall.operation.feign.UserFeignClient;
import com.cloudmall.operation.mapper.DailyStatsMapper;
import com.cloudmall.operation.vo.DailyStatsVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DailyStatsServiceImplTest {

    @Mock
    private DailyStatsMapper dailyStatsMapper;

    @Mock
    private OrderFeignClient orderFeignClient;

    @Mock
    private UserFeignClient userFeignClient;

    @Mock
    private ProductFeignClient productFeignClient;

    @InjectMocks
    private DailyStatsServiceImpl dailyStatsService;

    @Test
    @DisplayName("聚合订单与用户指标并 upsert 每日快照")
    void aggregateSuccess() {
        LocalDate date = LocalDate.of(2026, 12, 13);
        when(orderFeignClient.fetchDailyStats("2026-12-13")).thenReturn(Result.ok(Map.of(
                "orderCount", 12, "paidAmount", new BigDecimal("3999.00"), "canceledCount", 2)));
        when(userFeignClient.fetchDailyNewUsers("2026-12-13"))
                .thenReturn(Result.ok(new DailyUserStatsDTO(date, 3, 30)));

        DailyStatsVO vo = dailyStatsService.aggregate(date);

        assertEquals(12L, vo.getOrderCount());
        assertEquals(new BigDecimal("3999.00"), vo.getPaidAmount());
        assertEquals(3L, vo.getNewUserCount());
        assertEquals(2L, vo.getCanceledCount());
        ArgumentCaptor<DailyStats> captor = ArgumentCaptor.forClass(DailyStats.class);
        verify(dailyStatsMapper).upsert(captor.capture());
        assertEquals(date, captor.getValue().getStatDate());
    }

    @Test
    @DisplayName("下游不可用时聚合指标降级为 0 而不是抛出异常")
    void aggregateDegradesWhenDownstreamDown() {
        LocalDate date = LocalDate.of(2026, 12, 13);
        when(orderFeignClient.fetchDailyStats(any())).thenThrow(new RuntimeException("order down"));
        when(userFeignClient.fetchDailyNewUsers(any())).thenReturn(Result.fail(ErrorCode.SERVICE_UNAVAILABLE));

        DailyStatsVO vo = dailyStatsService.aggregate(date);

        assertEquals(0L, vo.getOrderCount());
        assertEquals(BigDecimal.ZERO, vo.getPaidAmount());
        assertEquals(0L, vo.getNewUserCount());
    }

    @Test
    @DisplayName("看板商品图表数据不可用时降级为空列表")
    void dashboardDegradesCharts() {
        when(dailyStatsMapper.selectRecent(anyInt())).thenReturn(List.of());
        when(dailyStatsMapper.selectByStatDate(any())).thenReturn(null);
        when(orderFeignClient.fetchDailyStats(any())).thenReturn(Result.ok(Map.of()));
        when(userFeignClient.fetchDailyNewUsers(any())).thenReturn(Result.ok(new DailyUserStatsDTO()));
        when(productFeignClient.fetchCategorySales()).thenThrow(new RuntimeException("product down"));
        when(productFeignClient.fetchTopProducts(any())).thenThrow(new RuntimeException("product down"));

        Map<String, Object> dashboard = dailyStatsService.dashboard();

        assertEquals(List.of(), dashboard.get("categorySales"));
        assertEquals(List.of(), dashboard.get("hotProducts"));
    }

    private ProductSimpleDTO product(Long id) {
        return new ProductSimpleDTO(id, 1L, "数码", "商品" + id, new BigDecimal("99.00"), 10, 5,
                "https://img/" + id + ".png", 1);
    }
}
