package com.cloudmall.common.dto.internal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 单商品库存扣减/回滚明细
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockOperateItemDTO implements Serializable {

    private Long productId;
    private Integer quantity;
}
