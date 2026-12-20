package com.cloudmall.order.vo;

import com.cloudmall.order.entity.OrderItem;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 订单商品明细视图对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemVO {

    private Long productId;
    private String productName;
    private String productImage;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal subtotal;

    public static OrderItemVO fromEntity(OrderItem item) {
        if (item == null) {
            return null;
        }
        return new OrderItemVO(item.getProductId(), item.getProductName(), item.getProductImage(),
                item.getUnitPrice(), item.getQuantity(), item.getSubtotal());
    }
}
