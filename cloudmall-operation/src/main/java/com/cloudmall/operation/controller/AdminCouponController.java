package com.cloudmall.operation.controller;

import com.cloudmall.common.annotation.OperationLog;
import com.cloudmall.common.annotation.RequireAdmin;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.common.result.Result;
import com.cloudmall.operation.dto.CouponCreateRequest;
import com.cloudmall.operation.service.CouponService;
import com.cloudmall.operation.vo.CouponRecordVO;
import com.cloudmall.operation.vo.CouponVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台优惠券管理接口（仅管理员）
 */
@Tag(name = "CloudMall-AdminCoupon", description = "后台优惠券管理接口")
@RestController
@RequestMapping("/api/operation/admin/coupons")
@RequireAdmin
@RequiredArgsConstructor
public class AdminCouponController {

    private final CouponService couponService;

    @Operation(summary = "后台优惠券分页查询")
    @GetMapping
    public Result<PageResult<CouponVO>> page(@RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
                                             @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
                                             @RequestParam(value = "status", required = false) Integer status,
                                             @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.ok(couponService.pageAdminCoupons(pageNum, pageSize, status, keyword));
    }

    @Operation(summary = "新增优惠券")
    @PostMapping
    @OperationLog(module = "优惠券管理", action = "新增优惠券")
    public Result<CouponVO> create(@Valid @RequestBody CouponCreateRequest request) {
        return Result.ok(couponService.createCoupon(request));
    }

    @Operation(summary = "启用/停用优惠券")
    @PutMapping("/{couponId}/status")
    @OperationLog(module = "优惠券管理", action = "修改优惠券状态")
    public Result<CouponVO> updateStatus(@PathVariable("couponId") Long couponId,
                                         @RequestParam("status") Integer status) {
        return Result.ok(couponService.updateCouponStatus(couponId, status));
    }

    @Operation(summary = "后台优惠券领取记录分页")
    @GetMapping("/records")
    public Result<PageResult<CouponRecordVO>> records(@RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
                                                      @RequestParam(value = "pageSize", defaultValue = "10") long pageSize,
                                                      @RequestParam(value = "userId", required = false) Long userId,
                                                      @RequestParam(value = "couponId", required = false) Long couponId,
                                                      @RequestParam(value = "status", required = false) Integer status) {
        return Result.ok(couponService.pageAdminRecords(pageNum, pageSize, userId, couponId, status));
    }
}
