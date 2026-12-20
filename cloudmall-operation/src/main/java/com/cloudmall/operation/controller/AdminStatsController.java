package com.cloudmall.operation.controller;

import com.cloudmall.common.annotation.OperationLog;
import com.cloudmall.common.annotation.RequireAdmin;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.operation.service.DailyStatsService;
import com.cloudmall.operation.vo.DailyStatsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

/**
 * 后台经营数据看板接口（仅管理员）
 */
@Tag(name = "CloudMall-AdminStats", description = "后台 ECharts 经营数据看板接口")
@RestController
@RequestMapping("/api/operation/admin/stats")
@RequireAdmin
@RequiredArgsConstructor
public class AdminStatsController {

    private final DailyStatsService dailyStatsService;

    @Operation(summary = "看板聚合数据（近7日趋势 + 商品图表 + 今日汇总）")
    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(dailyStatsService.dashboard());
    }

    @Operation(summary = "最近 N 天经营统计")
    @GetMapping("/recent")
    public Result<List<DailyStatsVO>> recent(@RequestParam(value = "days", defaultValue = "7") int days) {
        return Result.ok(dailyStatsService.listRecent(days));
    }

    @Operation(summary = "指定日期经营统计")
    @GetMapping("/daily")
    public Result<DailyStatsVO> daily(@RequestParam(value = "date", required = false) String date) {
        return Result.ok(dailyStatsService.getByDate(parseDate(date, LocalDate.now())));
    }

    @Operation(summary = "手动触发经营统计聚合（演示用）")
    @PostMapping("/aggregate")
    @OperationLog(module = "经营统计", action = "手动触发统计聚合")
    public Result<DailyStatsVO> aggregate(@RequestParam(value = "date", required = false) String date) {
        return Result.ok(dailyStatsService.aggregate(parseDate(date, LocalDate.now().minusDays(1))));
    }

    private LocalDate parseDate(String date, LocalDate defaultValue) {
        if (date == null || date.isBlank()) {
            return defaultValue;
        }
        try {
            return LocalDate.parse(date);
        } catch (DateTimeParseException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "日期格式应为 yyyy-MM-dd");
        }
    }
}
