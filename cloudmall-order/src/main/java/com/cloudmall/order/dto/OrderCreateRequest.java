package com.cloudmall.order.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 创建订单请求（支持使用优惠券与指定购物车项）
 */
@Data
public class OrderCreateRequest {

    @NotNull(message = "收货地址不能为空")
    private Long addressId;

    /** 优惠券领取记录ID，可为空表示不使用优惠券 */
    private Long couponRecordId;

    /** 参与结算的购物车项ID集合，为空表示使用所有已勾选项 */
    private List<Long> cartItemIds;
}
