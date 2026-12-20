package com.cloudmall.order.service.impl;

import com.cloudmall.common.dto.internal.ProductSimpleDTO;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.Result;
import com.cloudmall.order.dto.CartAddRequest;
import com.cloudmall.order.entity.CartItem;
import com.cloudmall.order.feign.ProductFeignClient;
import com.cloudmall.order.mapper.CartItemMapper;
import com.cloudmall.order.vo.CartItemVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceImplTest {

    @Mock
    private CartItemMapper cartItemMapper;

    @Mock
    private ProductFeignClient productFeignClient;

    @InjectMocks
    private CartServiceImpl cartService;

    private ProductSimpleDTO product(Long id, String name, String price, int stock, int status) {
        return new ProductSimpleDTO(id, 1L, "数码", name, new BigDecimal(price), stock, 10,
                "https://img/" + id + ".png", status);
    }

    @Test
    @DisplayName("购物车列表聚合商品信息并计算小计")
    void listMyCart() {
        CartItem item = new CartItem(1L, 2L, 10L, 2, 1, LocalDateTime.now());
        when(cartItemMapper.selectList(any())).thenReturn(List.of(item));
        when(productFeignClient.batchGetProducts(any())).thenReturn(Result.ok(List.of(product(10L, "手机", "1999.00", 50, 1))));

        List<CartItemVO> result = cartService.listMyCart(2L);

        assertEquals(1, result.size());
        CartItemVO vo = result.get(0);
        assertEquals("手机", vo.getProductName());
        assertEquals(new BigDecimal("3998.00"), vo.getSubtotal());
        assertTrue(vo.getAvailable());
    }

    @Test
    @DisplayName("商品服务不可用时购物车列表降级而非报错")
    void listMyCartDegradeWhenProductServiceDown() {
        CartItem item = new CartItem(1L, 2L, 10L, 2, 1, LocalDateTime.now());
        when(cartItemMapper.selectList(any())).thenReturn(List.of(item));
        when(productFeignClient.batchGetProducts(any())).thenReturn(Result.fail(ErrorCode.SERVICE_UNAVAILABLE));

        List<CartItemVO> result = cartService.listMyCart(2L);

        assertEquals(1, result.size());
        assertFalse(result.get(0).getAvailable());
    }

    @Test
    @DisplayName("首次加入购物车写入勾选状态为已勾选")
    void addToCartNewItem() {
        when(productFeignClient.batchGetProducts(any()))
                .thenReturn(Result.ok(List.of(product(10L, "手机", "1999.00", 50, 1))));
        when(cartItemMapper.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            CartItem saved = invocation.getArgument(0);
            saved.setId(100L);
            return 1;
        }).when(cartItemMapper).insert(any(CartItem.class));

        CartAddRequest request = new CartAddRequest();
        request.setProductId(10L);
        request.setQuantity(2);

        CartItemVO vo = cartService.addToCart(2L, request);

        assertEquals(100L, vo.getId());
        assertEquals(2, vo.getQuantity());
        assertEquals(1, vo.getChecked());
        assertEquals(new BigDecimal("3998.00"), vo.getSubtotal());
    }

    @Test
    @DisplayName("库存不足时加入购物车抛出 INSUFFICIENT_STOCK")
    void addToCartInsufficientStock() {
        when(productFeignClient.batchGetProducts(any()))
                .thenReturn(Result.ok(List.of(product(10L, "手机", "1999.00", 1, 1))));
        when(cartItemMapper.selectOne(any())).thenReturn(null);

        CartAddRequest request = new CartAddRequest();
        request.setProductId(10L);
        request.setQuantity(3);

        BusinessException ex = assertThrows(BusinessException.class, () -> cartService.addToCart(2L, request));
        assertEquals(ErrorCode.INSUFFICIENT_STOCK.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("下架商品不允许加入购物车")
    void addToCartOffShelfProduct() {
        when(productFeignClient.batchGetProducts(any()))
                .thenReturn(Result.ok(List.of(product(10L, "旧手机", "1999.00", 50, 0))));

        CartAddRequest request = new CartAddRequest();
        request.setProductId(10L);
        request.setQuantity(1);

        BusinessException ex = assertThrows(BusinessException.class, () -> cartService.addToCart(2L, request));
        assertEquals(ErrorCode.PRODUCT_OFF_SHELF.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("操作他人购物车项被拒绝")
    void updateQuantityNotOwner() {
        when(cartItemMapper.selectById(1L)).thenReturn(new CartItem(1L, 99L, 10L, 1, 1, LocalDateTime.now()));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> cartService.updateQuantity(2L, 1L, 5));
        assertEquals(ErrorCode.FORBIDDEN.getCode(), ex.getCode());
    }
}
