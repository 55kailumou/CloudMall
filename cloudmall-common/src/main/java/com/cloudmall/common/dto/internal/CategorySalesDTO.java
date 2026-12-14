package com.cloudmall.common.dto.internal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 分类销量聚合统计 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategorySalesDTO implements Serializable {

    private Long categoryId;
    private String categoryName;
    private long salesCount;
}
