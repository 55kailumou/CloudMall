package com.cloudmall.product.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 商品分页与多条件检索查询参数
 */
@Data
public class ProductQuery {

    private long pageNum = 1L;

    private long pageSize = 10L;

    private Long categoryId;

    private String keyword;

    private BigDecimal minPrice;

    private BigDecimal maxPrice;

    /**
     * 后台筛选商品状态（0下架 / 1上架）；前台检索忽略该字段，固定仅查上架商品
     */
    private Integer status;

    /**
     * 排序方式：default / sales / price_asc / price_desc
     */
    private String sort = "default";
}
