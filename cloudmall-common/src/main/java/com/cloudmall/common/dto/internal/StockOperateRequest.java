package com.cloudmall.common.dto.internal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 批量库存扣减/回滚请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockOperateRequest implements Serializable {

    private String orderNo;
    private List<StockOperateItemDTO> items;
}
