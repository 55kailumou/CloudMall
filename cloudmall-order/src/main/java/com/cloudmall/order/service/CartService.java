package com.cloudmall.order.service;

import com.cloudmall.order.dto.CartAddRequest;
import com.cloudmall.order.vo.CartItemVO;

import java.util.List;

/**
 * 购物车服务
 */
public interface CartService {

    /** 当前用户购物车列表（聚合商品信息） */
    List<CartItemVO> listMyCart(Long userId);

    /** 购物车商品种类数（用于角标） */
    long countMyCart(Long userId);

    /** 加入购物车（已存在则累加数量） */
    CartItemVO addToCart(Long userId, CartAddRequest request);

    /** 修改数量 */
    CartItemVO updateQuantity(Long userId, Long cartItemId, Integer quantity);

    /** 勾选 / 取消勾选 */
    CartItemVO setChecked(Long userId, Long cartItemId, Boolean checked);

    /** 全选 / 全不选 */
    void setAllChecked(Long userId, Boolean checked);

    /** 删除购物车项 */
    void removeItem(Long userId, Long cartItemId);
}
