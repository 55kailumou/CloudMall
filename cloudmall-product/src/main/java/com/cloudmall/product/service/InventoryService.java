package com.cloudmall.product.service;

import com.cloudmall.common.dto.internal.StockOperateRequest;

/**
 * 库存原子扣减与补偿回滚服务
 */
public interface InventoryService {

    /**
     * 原子扣减整批商品库存（任一失败则整批回滚）
     */
    void deductStock(StockOperateRequest req);

    /**
     * 补偿回滚整批商品库存
     */
    void rollbackStock(StockOperateRequest req);
}
