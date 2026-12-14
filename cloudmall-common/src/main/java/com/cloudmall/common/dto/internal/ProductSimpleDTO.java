package com.cloudmall.common.dto.internal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 内部跨服务商品精简 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductSimpleDTO implements Serializable {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private String name;
    private BigDecimal price;
    private Integer stock;
    private Integer sales;
    private String imageUrl;
    private Integer status;
}
