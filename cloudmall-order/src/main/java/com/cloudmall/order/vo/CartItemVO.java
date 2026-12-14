package com.cloudmall.order.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 购物车项视图对象（聚合商品服务信息）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartItemVO {

    private Long id;
    private Long productId;
    private String productName;
    private String productImage;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal subtotal;
    private Integer checked;
    private Integer stock;
    private Integer productStatus;
    /** 商品是否可正常结算（已上架且库存充足） */
    private Boolean available;
}
