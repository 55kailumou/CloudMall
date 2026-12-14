package com.cloudmall.user.controller;

import com.cloudmall.common.dto.internal.AddressSnapshotDTO;
import com.cloudmall.common.dto.internal.DailyUserStatsDTO;
import com.cloudmall.common.dto.internal.UserSimpleDTO;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.user.service.AddressService;
import com.cloudmall.user.service.UserService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

/**
 * 仅供微服务间 OpenFeign 调用的内部用户接口（网关已隔离 /internal/**）
 */
@Hidden
@RestController
@RequestMapping("/internal/user")
@RequiredArgsConstructor
public class InternalUserController {

    private final UserService userService;
    private final AddressService addressService;

    @GetMapping("/address/{addressId}")
    public Result<AddressSnapshotDTO> fetchAddressSnapshot(
            @PathVariable("addressId") Long addressId,
            @RequestParam("userId") Long userId) {
        return Result.ok(addressService.getAddressSnapshot(addressId, userId));
    }

    @PostMapping("/batch-simple")
    public Result<Map<Long, UserSimpleDTO>> fetchUsersByIds(@RequestBody(required = false) List<Long> userIds) {
        return Result.ok(userService.batchGetUserSimple(userIds));
    }

    @GetMapping("/stats/daily-new")
    public Result<DailyUserStatsDTO> fetchDailyUserStats(
            @RequestParam(value = "date", required = false) String date) {
        LocalDate statDate = LocalDate.now();
        if (StringUtils.hasText(date)) {
            try {
                statDate = LocalDate.parse(date.trim());
            } catch (DateTimeParseException ex) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "日期格式须为 yyyy-MM-dd");
            }
        }
        return Result.ok(userService.getDailyUserStats(statDate));
    }
}
