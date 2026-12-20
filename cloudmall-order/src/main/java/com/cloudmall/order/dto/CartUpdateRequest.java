package com.cloudmall.order.dto;

import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 购物车项更新请求（数量 / 勾选状态）
 */
@Data
public class CartUpdateRequest {

    @Min(value = 1, message = "购买数量至少为1")
    private Integer quantity;

    private Integer checked;
}
