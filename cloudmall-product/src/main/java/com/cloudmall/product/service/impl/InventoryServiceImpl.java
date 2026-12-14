package com.cloudmall.product.service.impl;

import com.cloudmall.common.dto.internal.StockOperateItemDTO;
import com.cloudmall.common.dto.internal.StockOperateRequest;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.product.entity.Product;
import com.cloudmall.product.enums.ProductStatus;
import com.cloudmall.product.mapper.ProductMapper;
import com.cloudmall.product.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.TreeMap;

/**
 * 库存服务实现：
 * 1. 同商品合并数量并按 productId 升序加锁，避免并发下单产生行锁死锁；
 * 2. 单条 SQL 条件更新 (WHERE status = 1 AND stock >= qty) 防止超卖；
 * 3. 任意商品失败即抛异常触发整批事务回滚。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final ProductMapper productMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deductStock(StockOperateRequest req) {
        TreeMap<Long, Integer> mergedItems = mergeAndValidate(req, "库存扣减");
        for (Map.Entry<Long, Integer> entry : mergedItems.entrySet()) {
            Long productId = entry.getKey();
            int quantity = entry.getValue();
            int updated = productMapper.deductStock(productId, quantity);
            if (updated == 0) {
                Product product = productMapper.selectById(productId);
                if (product == null) {
                    throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND, "商品不存在: productId=" + productId);
                }
                if (!Integer.valueOf(ProductStatus.ON_SHELF.getCode()).equals(product.getStatus())) {
                    throw new BusinessException(ErrorCode.PRODUCT_OFF_SHELF, "商品已下架: " + product.getName());
                }
                throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK, "商品库存不足: " + product.getName());
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollbackStock(StockOperateRequest req) {
        TreeMap<Long, Integer> mergedItems = mergeAndValidate(req, "库存回滚");
        for (Map.Entry<Long, Integer> entry : mergedItems.entrySet()) {
            Long productId = entry.getKey();
            int quantity = entry.getValue();
            int updated = productMapper.rollbackStock(productId, quantity);
            if (updated == 0) {
                log.warn("库存回滚未命中商品记录（可能已被删除）: orderNo={}, productId={}, quantity={}",
                        req.getOrderNo(), productId, quantity);
            }
        }
    }

    private TreeMap<Long, Integer> mergeAndValidate(StockOperateRequest req, String action) {
        if (req == null || req.getItems() == null || req.getItems().isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, action + "明细不能为空");
        }
        TreeMap<Long, Integer> merged = new TreeMap<>();
        for (StockOperateItemDTO item : req.getItems()) {
            if (item == null || item.getProductId() == null
                    || item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, action + "商品ID不能为空且数量必须大于0");
            }
            merged.merge(item.getProductId(), item.getQuantity(), Integer::sum);
        }
        return merged;
    }
}
