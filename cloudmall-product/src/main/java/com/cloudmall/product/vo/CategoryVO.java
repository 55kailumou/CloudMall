package com.cloudmall.product.vo;

import com.cloudmall.product.entity.Category;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品分类视图对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryVO {

    private Long id;
    private String name;
    private Long parentId;
    private Integer sortOrder;
    private Integer status;

    public static CategoryVO fromEntity(Category category) {
        if (category == null) {
            return null;
        }
        return new CategoryVO(
                category.getId(),
                category.getName(),
                category.getParentId(),
                category.getSortOrder(),
                category.getStatus()
        );
    }
}
