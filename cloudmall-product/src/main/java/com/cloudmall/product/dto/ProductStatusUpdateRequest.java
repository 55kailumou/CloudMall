package com.cloudmall.product.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 后台商品上下架状态变更请求 DTO
 */
@Data
public class ProductStatusUpdateRequest {

    @NotNull(message = "商品状态不能为空")
    private Integer status;
}
