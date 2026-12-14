package com.cloudmall.operation.controller;

import com.cloudmall.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 服务健康探测接口
 */
@Tag(name = "Operation-Health", description = "营销统计服务探活接口")
@RestController
@RequestMapping("/api/operation")
public class OperationPingController {

    @Value("${spring.application.name}")
    private String serviceName;

    @Value("${server.port}")
    private String port;

    @Operation(summary = "服务健康探测")
    @GetMapping("/ping")
    public Result<Map<String, String>> ping() {
        return Result.ok(Map.of("service", serviceName, "port", port));
    }
}
