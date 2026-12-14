package com.cloudmall.order.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 购物车勾选状态请求
 */
@Data
public class CartCheckedRequest {

    @NotNull(message = "勾选状态不能为空")
    private Boolean checked;
}
