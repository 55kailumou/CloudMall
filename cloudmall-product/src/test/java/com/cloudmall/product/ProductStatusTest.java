package com.cloudmall.product;

import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.product.enums.ProductStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProductStatusTest {

    @Test
    void testFromCodeValid() {
        ProductStatus offShelf = ProductStatus.fromCode(0);
        assertEquals(ProductStatus.OFF_SHELF, offShelf);
        assertEquals(0, offShelf.getCode());
        assertEquals("下架", offShelf.getDesc());

        ProductStatus onShelf = ProductStatus.fromCode(1);
        assertEquals(ProductStatus.ON_SHELF, onShelf);
        assertEquals(1, onShelf.getCode());
        assertEquals("上架", onShelf.getDesc());
    }

    @Test
    void testFromCodeNullRejected() {
        BusinessException ex = assertThrows(BusinessException.class, () -> ProductStatus.fromCode(null));
        assertEquals(ErrorCode.INVALID_PRODUCT_STATE.getCode(), ex.getCode());
    }

    @Test
    void testFromCodeUnknownRejected() {
        int[] unknownCodes = {-1, 2, 99};
        for (int code : unknownCodes) {
            BusinessException ex = assertThrows(BusinessException.class, () -> ProductStatus.fromCode(code));
            assertEquals(ErrorCode.INVALID_PRODUCT_STATE.getCode(), ex.getCode());
        }
    }
}
