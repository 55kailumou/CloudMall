package com.cloudmall.user.controller;

import com.cloudmall.common.annotation.OperationLog;
import com.cloudmall.common.context.UserContext;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.user.dto.AddressSaveRequest;
import com.cloudmall.user.service.AddressService;
import com.cloudmall.user.vo.AddressVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "CloudMall-Address", description = "买家地址簿接口")
@RestController
@RequestMapping("/api/user/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @Operation(summary = "查询我的收货地址")
    @GetMapping
    public Result<List<AddressVO>> myAddresses() {
        return Result.ok(addressService.listMyAddresses(requireUid()));
    }

    @Operation(summary = "新增收货地址")
    @OperationLog(module = "地址簿", action = "新增地址")
    @PostMapping
    public Result<AddressVO> addAddress(@Valid @RequestBody AddressSaveRequest req) {
        return Result.ok(addressService.createAddress(requireUid(), req));
    }

    @Operation(summary = "编辑收货地址")
    @OperationLog(module = "地址簿", action = "编辑地址")
    @PutMapping("/{id}")
    public Result<AddressVO> editAddress(@PathVariable("id") Long id, @Valid @RequestBody AddressSaveRequest req) {
        return Result.ok(addressService.updateAddress(requireUid(), id, req));
    }

    @Operation(summary = "设为默认地址")
    @OperationLog(module = "地址簿", action = "切换默认地址")
    @PutMapping("/{id}/default")
    public Result<Void> markDefault(@PathVariable("id") Long id) {
        addressService.setDefaultAddress(requireUid(), id);
        return Result.ok();
    }

    @Operation(summary = "删除收货地址")
    @OperationLog(module = "地址簿", action = "删除地址")
    @DeleteMapping("/{id}")
    public Result<Void> removeAddress(@PathVariable("id") Long id) {
        addressService.deleteAddress(requireUid(), id);
        return Result.ok();
    }

    private Long requireUid() {
        Long uid = UserContext.getUserId();
        if (uid == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return uid;
    }
}
