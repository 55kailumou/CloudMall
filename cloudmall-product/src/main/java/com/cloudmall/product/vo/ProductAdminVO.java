package com.cloudmall.product.vo;

import com.cloudmall.product.entity.Product;
import com.cloudmall.product.enums.ProductStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 后台商品管理视图对象（含跨服务 Feign 回填的创建人昵称）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductAdminVO {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private Long creatorId;
    private String creatorNickname;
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

    public static ProductAdminVO fromEntity(Product product, String categoryName, String creatorNickname) {
        if (product == null) {
            return null;
        }
        String statusDesc = product.getStatus() == null ? null : ProductStatus.fromCode(product.getStatus()).getDesc();
        return new ProductAdminVO(
                product.getId(),
                product.getCategoryId(),
                categoryName,
                product.getCreatorId(),
                creatorNickname,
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
