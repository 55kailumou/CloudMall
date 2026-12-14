package com.cloudmall.product.enums;

import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import lombok.Getter;

/**
 * 商品上下架状态枚举
 */
@Getter
public enum ProductStatus {

    OFF_SHELF(0, "下架"),
    ON_SHELF(1, "上架");

    private final int code;
    private final String desc;

    ProductStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ProductStatus fromCode(Integer code) {
        if (code == null) {
            throw new BusinessException(ErrorCode.INVALID_PRODUCT_STATE, "商品状态不能为空");
        }
        for (ProductStatus value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new BusinessException(ErrorCode.INVALID_PRODUCT_STATE, "未知商品状态: " + code);
    }
}
