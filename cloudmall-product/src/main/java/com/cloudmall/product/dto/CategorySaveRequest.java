package com.cloudmall.product.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台新增/编辑商品分类请求 DTO
 */
@Data
public class CategorySaveRequest {

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 50, message = "分类名称不能超过50个字符")
    private String name;

    @Min(value = 0, message = "父分类ID不能小于0")
    private Long parentId = 0L;

    @Min(value = 0, message = "排序权重不能小于0")
    private Integer sortOrder = 0;
}
