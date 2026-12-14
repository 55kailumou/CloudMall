package com.cloudmall.product;

import com.cloudmall.common.dto.internal.StockOperateItemDTO;
import com.cloudmall.common.dto.internal.StockOperateRequest;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.product.entity.Product;
import com.cloudmall.product.enums.ProductStatus;
import com.cloudmall.product.mapper.ProductMapper;
import com.cloudmall.product.service.impl.InventoryServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceImplTest {

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private InventoryServiceImpl inventoryService;

    @Test
    void testDeductStockAllSuccess() {
        when(productMapper.deductStock(1L, 2)).thenReturn(1);
        when(productMapper.deductStock(2L, 3)).thenReturn(1);

        StockOperateRequest req = new StockOperateRequest("ORD-1001", List.of(
                new StockOperateItemDTO(1L, 2),
                new StockOperateItemDTO(2L, 3)
        ));

        assertDoesNotThrow(() -> inventoryService.deductStock(req));

        verify(productMapper).deductStock(1L, 2);
        verify(productMapper).deductStock(2L, 3);
        verify(productMapper, never()).selectById(any());
    }

    @Test
    void testDeductStockInvalidItemsRejected() {
        // null request
        BusinessException nullReq = assertThrows(BusinessException.class,
                () -> inventoryService.deductStock(null));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), nullReq.getCode());

        // null items
        BusinessException nullItems = assertThrows(BusinessException.class,
                () -> inventoryService.deductStock(new StockOperateRequest("ORD-1", null)));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), nullItems.getCode());

        // empty items
        BusinessException emptyItems = assertThrows(BusinessException.class,
                () -> inventoryService.deductStock(new StockOperateRequest("ORD-2", Collections.emptyList())));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), emptyItems.getCode());

        // quantity == 0
        BusinessException zeroQty = assertThrows(BusinessException.class,
                () -> inventoryService.deductStock(new StockOperateRequest("ORD-3",
                        List.of(new StockOperateItemDTO(1L, 0)))));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), zeroQty.getCode());

        // quantity < 0
        BusinessException negQty = assertThrows(BusinessException.class,
                () -> inventoryService.deductStock(new StockOperateRequest("ORD-4",
                        List.of(new StockOperateItemDTO(1L, -3)))));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), negQty.getCode());

        // null quantity
        BusinessException nullQty = assertThrows(BusinessException.class,
                () -> inventoryService.deductStock(new StockOperateRequest("ORD-5",
                        List.of(new StockOperateItemDTO(1L, null)))));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), nullQty.getCode());

        // null productId
        BusinessException nullProductId = assertThrows(BusinessException.class,
                () -> inventoryService.deductStock(new StockOperateRequest("ORD-6",
                        List.of(new StockOperateItemDTO(null, 2)))));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), nullProductId.getCode());

        verifyNoInteractions(productMapper);
    }

    @Test
    void testDeductStockSameProductIdMergedOnce() {
        when(productMapper.deductStock(10L, 6)).thenReturn(1);

        StockOperateRequest req = new StockOperateRequest("ORD-MERGE", List.of(
                new StockOperateItemDTO(10L, 2),
                new StockOperateItemDTO(10L, 3),
                new StockOperateItemDTO(10L, 1)
        ));

        assertDoesNotThrow(() -> inventoryService.deductStock(req));

        verify(productMapper, times(1)).deductStock(10L, 6);
        verifyNoMoreInteractions(productMapper);
    }

    @Test
    void testDeductStockZeroUpdatedHitsProductNotFound() {
        when(productMapper.deductStock(99L, 1)).thenReturn(0);
        when(productMapper.selectById(99L)).thenReturn(null);

        StockOperateRequest req = new StockOperateRequest("ORD-404", List.of(
                new StockOperateItemDTO(99L, 1)
        ));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inventoryService.deductStock(req));
        assertEquals(ErrorCode.PRODUCT_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void testDeductStockZeroUpdatedHitsProductOffShelf() {
        Product offShelfProduct = buildProduct(5L, ProductStatus.OFF_SHELF.getCode(), 50);
        when(productMapper.deductStock(5L, 1)).thenReturn(0);
        when(productMapper.selectById(5L)).thenReturn(offShelfProduct);

        StockOperateRequest req = new StockOperateRequest("ORD-OFF", List.of(
                new StockOperateItemDTO(5L, 1)
        ));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inventoryService.deductStock(req));
        assertEquals(ErrorCode.PRODUCT_OFF_SHELF.getCode(), ex.getCode());
    }

    @Test
    void testDeductStockZeroUpdatedHitsInsufficientStock() {
        Product onShelfProduct = buildProduct(6L, ProductStatus.ON_SHELF.getCode(), 3);
        when(productMapper.deductStock(6L, 10)).thenReturn(0);
        when(productMapper.selectById(6L)).thenReturn(onShelfProduct);

        StockOperateRequest req = new StockOperateRequest("ORD-LOW", List.of(
                new StockOperateItemDTO(6L, 10)
        ));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> inventoryService.deductStock(req));
        assertEquals(ErrorCode.INSUFFICIENT_STOCK.getCode(), ex.getCode());
    }

    @Test
    void testDeductStockCalledInAscendingProductIdOrder() {
        when(productMapper.deductStock(10L, 5)).thenReturn(1);
        when(productMapper.deductStock(20L, 4)).thenReturn(1);
        when(productMapper.deductStock(30L, 1)).thenReturn(1);

        StockOperateRequest req = new StockOperateRequest("ORD-SORT", List.of(
                new StockOperateItemDTO(30L, 1),
                new StockOperateItemDTO(10L, 2),
                new StockOperateItemDTO(20L, 4),
                new StockOperateItemDTO(10L, 3)
        ));

        assertDoesNotThrow(() -> inventoryService.deductStock(req));

        InOrder inOrder = inOrder(productMapper);
        inOrder.verify(productMapper).deductStock(10L, 5);
        inOrder.verify(productMapper).deductStock(20L, 4);
        inOrder.verify(productMapper).deductStock(30L, 1);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    void testRollbackStockSuccess() {
        when(productMapper.rollbackStock(10L, 1)).thenReturn(1);
        when(productMapper.rollbackStock(20L, 5)).thenReturn(1);

        StockOperateRequest req = new StockOperateRequest("ORD-RB", List.of(
                new StockOperateItemDTO(20L, 2),
                new StockOperateItemDTO(10L, 1),
                new StockOperateItemDTO(20L, 3)
        ));

        assertDoesNotThrow(() -> inventoryService.rollbackStock(req));

        verify(productMapper, times(1)).rollbackStock(10L, 1);
        verify(productMapper, times(1)).rollbackStock(20L, 5);
        verifyNoMoreInteractions(productMapper);
    }

    @Test
    void testRollbackStockInvalidItemsRejected() {
        BusinessException emptyEx = assertThrows(BusinessException.class,
                () -> inventoryService.rollbackStock(new StockOperateRequest("ORD-RB-EMPTY", Collections.emptyList())));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), emptyEx.getCode());

        BusinessException badQtyEx = assertThrows(BusinessException.class,
                () -> inventoryService.rollbackStock(new StockOperateRequest("ORD-RB-BAD",
                        List.of(new StockOperateItemDTO(1L, 0)))));
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), badQtyEx.getCode());

        verifyNoInteractions(productMapper);
    }

    private Product buildProduct(Long id, Integer status, Integer stock) {
        LocalDateTime now = LocalDateTime.now();
        return new Product(id, 1L, 1L, "测试商品", "副标题",
                new BigDecimal("99.00"), stock, 0, null, status, "详情", now, now);
    }
}
