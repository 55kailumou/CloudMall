package com.cloudmall.product.vo;

import com.cloudmall.product.entity.Product;
import com.cloudmall.product.enums.ProductStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品展示视图对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductVO {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private String name;
    private String subtitle;
    private BigDecimal price;
    private Integer stock;
    private Integer sales;
    private String imageUrl;
    private Integer status;
    private String statusDesc;
    private String description;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public static ProductVO fromEntity(Product product, String categoryName) {
        if (product == null) {
            return null;
        }
        String statusDesc = product.getStatus() == null ? null : ProductStatus.fromCode(product.getStatus()).getDesc();
        return new ProductVO(
                product.getId(),
                product.getCategoryId(),
                categoryName,
                product.getName(),
                product.getSubtitle(),
                product.getPrice(),
                product.getStock(),
                product.getSales(),
                product.getImageUrl(),
                product.getStatus(),
                statusDesc,
                product.getDescription(),
                product.getCreateTime(),
                product.getUpdateTime()
        );
    }
}
