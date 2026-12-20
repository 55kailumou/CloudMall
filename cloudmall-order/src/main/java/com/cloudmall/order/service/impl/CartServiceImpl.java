package com.cloudmall.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.cloudmall.common.dto.internal.ProductSimpleDTO;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.order.dto.CartAddRequest;
import com.cloudmall.order.entity.CartItem;
import com.cloudmall.order.feign.ProductFeignClient;
import com.cloudmall.order.mapper.CartItemMapper;
import com.cloudmall.order.service.CartService;
import com.cloudmall.order.vo.CartItemVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 购物车服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartItemMapper cartItemMapper;
    private final ProductFeignClient productFeignClient;

    @Override
    public List<CartItemVO> listMyCart(Long userId) {
        List<CartItem> items = cartItemMapper.selectList(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .orderByDesc(CartItem::getCreateTime)
                .orderByDesc(CartItem::getId));
        if (items.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, ProductSimpleDTO> productMap = loadProducts(items.stream().map(CartItem::getProductId).distinct().toList());
        List<CartItemVO> result = new ArrayList<>(items.size());
        for (CartItem item : items) {
            result.add(toVO(item, productMap.get(item.getProductId())));
        }
        return result;
    }

    @Override
    public long countMyCart(Long userId) {
        return cartItemMapper.selectCount(new LambdaQueryWrapper<CartItem>().eq(CartItem::getUserId, userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartItemVO addToCart(Long userId, CartAddRequest request) {
        if (request.getQuantity() == null || request.getQuantity() < 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "购买数量至少为1");
        }
        ProductSimpleDTO product = requireProduct(request.getProductId());
        if (product.getStatus() == null || product.getStatus() != 1) {
            throw new BusinessException(ErrorCode.PRODUCT_OFF_SHELF, "商品「" + product.getName() + "」已下架");
        }
        CartItem existing = cartItemMapper.selectOne(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .eq(CartItem::getProductId, request.getProductId())
                .last("LIMIT 1"));
        int quantity = request.getQuantity() + (existing == null ? 0 : existing.getQuantity());
        if (product.getStock() == null || product.getStock() < quantity) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK,
                    "商品「" + product.getName() + "」库存不足，当前库存 " + product.getStock());
        }
        if (existing == null) {
            CartItem item = new CartItem(null, userId, request.getProductId(), quantity, 1, LocalDateTime.now());
            cartItemMapper.insert(item);
            return toVO(item, product);
        }
        existing.setQuantity(quantity);
        existing.setChecked(1);
        cartItemMapper.updateById(existing);
        return toVO(existing, product);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartItemVO updateQuantity(Long userId, Long cartItemId, Integer quantity) {
        if (quantity == null || quantity < 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "购买数量至少为1");
        }
        CartItem item = requireOwnedItem(userId, cartItemId);
        ProductSimpleDTO product = requireProduct(item.getProductId());
        if (product.getStock() != null && product.getStock() < quantity) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_STOCK,
                    "商品「" + product.getName() + "」库存不足，当前库存 " + product.getStock());
        }
        item.setQuantity(quantity);
        cartItemMapper.updateById(item);
        return toVO(item, product);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartItemVO setChecked(Long userId, Long cartItemId, Boolean checked) {
        CartItem item = requireOwnedItem(userId, cartItemId);
        item.setChecked(Boolean.TRUE.equals(checked) ? 1 : 0);
        cartItemMapper.updateById(item);
        Map<Long, ProductSimpleDTO> productMap = loadProducts(List.of(item.getProductId()));
        return toVO(item, productMap.get(item.getProductId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setAllChecked(Long userId, Boolean checked) {
        cartItemMapper.update(null, new LambdaUpdateWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .set(CartItem::getChecked, Boolean.TRUE.equals(checked) ? 1 : 0));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeItem(Long userId, Long cartItemId) {
        CartItem item = requireOwnedItem(userId, cartItemId);
        cartItemMapper.deleteById(item.getId());
    }

    private CartItem requireOwnedItem(Long userId, Long cartItemId) {
        CartItem item = cartItemMapper.selectById(cartItemId);
        if (item == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "购物车商品不存在");
        }
        if (!item.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权操作他人的购物车");
        }
        return item;
    }

    private ProductSimpleDTO requireProduct(Long productId) {
        Map<Long, ProductSimpleDTO> map = loadProducts(List.of(productId));
        ProductSimpleDTO product = map.get(productId);
        if (product == null) {
            throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        return product;
    }

    /**
     * 批量获取商品信息，下游不可用时记录告警并返回空结果（读路径降级）。
     */
    private Map<Long, ProductSimpleDTO> loadProducts(List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            Result<List<ProductSimpleDTO>> result = productFeignClient.batchGetProducts(productIds);
            if (result == null || result.getCode() != ErrorCode.SUCCESS.getCode() || result.getData() == null) {
                log.warn("查询商品信息失败，productIds={}，result={}", productIds, result);
                return Collections.emptyMap();
            }
            return result.getData().stream().collect(Collectors.toMap(ProductSimpleDTO::getId, Function.identity(), (a, b) -> a));
        } catch (Exception ex) {
            log.warn("调用商品服务异常，productIds={}，error={}", productIds, ex.getMessage());
            return Collections.emptyMap();
        }
    }

    private CartItemVO toVO(CartItem item, ProductSimpleDTO product) {
        CartItemVO vo = new CartItemVO();
        vo.setId(item.getId());
        vo.setProductId(item.getProductId());
        vo.setQuantity(item.getQuantity());
        vo.setChecked(item.getChecked());
        if (product != null) {
            vo.setProductName(product.getName());
            vo.setProductImage(product.getImageUrl());
            vo.setUnitPrice(product.getPrice());
            vo.setStock(product.getStock());
            vo.setProductStatus(product.getStatus());
            BigDecimal unitPrice = product.getPrice() == null ? BigDecimal.ZERO : product.getPrice();
            vo.setSubtotal(unitPrice.multiply(BigDecimal.valueOf(item.getQuantity())));
            vo.setAvailable(isAvailable(product, item.getQuantity()));
        } else {
            vo.setSubtotal(BigDecimal.ZERO);
            vo.setAvailable(false);
        }
        return vo;
    }

    private boolean isAvailable(ProductSimpleDTO product, Integer quantity) {
        return product != null && product.getStatus() != null && product.getStatus() == 1
                && product.getStock() != null && quantity != null && product.getStock() >= quantity;
    }
}
