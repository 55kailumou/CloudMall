package com.cloudmall.product;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudmall.common.dto.internal.UserSimpleDTO;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.common.result.Result;
import com.cloudmall.product.dto.ProductQuery;
import com.cloudmall.product.entity.Category;
import com.cloudmall.product.entity.Product;
import com.cloudmall.product.enums.ProductStatus;
import com.cloudmall.product.feign.UserFeignClient;
import com.cloudmall.product.mapper.CategoryMapper;
import com.cloudmall.product.mapper.ProductMapper;
import com.cloudmall.product.service.impl.ProductServiceImpl;
import com.cloudmall.product.vo.ProductAdminVO;
import com.cloudmall.product.vo.ProductVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductMapper productMapper;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private UserFeignClient userFeignClient;

    @InjectMocks
    private ProductServiceImpl productService;

    @BeforeAll
    static void initMybatisLambdaCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Product.class);
        TableInfoHelper.initTableInfo(assistant, Category.class);
    }

    @Test
    void testChangeStatusOnShelfWithZeroStockRejected() {
        Product product = buildProduct(1L, 1L, 1L, 0, ProductStatus.OFF_SHELF.getCode());
        when(productMapper.selectById(1L)).thenReturn(product);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.changeStatus(1L, ProductStatus.ON_SHELF.getCode()));
        assertEquals(ErrorCode.INVALID_PRODUCT_STATE.getCode(), ex.getCode());
        verify(productMapper, never()).updateById(any(Product.class));
    }

    @Test
    void testChangeStatusUnchangedRejected() {
        Product onShelf = buildProduct(1L, 1L, 1L, 10, ProductStatus.ON_SHELF.getCode());
        when(productMapper.selectById(1L)).thenReturn(onShelf);

        BusinessException ex1 = assertThrows(BusinessException.class,
                () -> productService.changeStatus(1L, ProductStatus.ON_SHELF.getCode()));
        assertEquals(ErrorCode.INVALID_PRODUCT_STATE.getCode(), ex1.getCode());

        Product offShelf = buildProduct(2L, 1L, 1L, 10, ProductStatus.OFF_SHELF.getCode());
        when(productMapper.selectById(2L)).thenReturn(offShelf);

        BusinessException ex2 = assertThrows(BusinessException.class,
                () -> productService.changeStatus(2L, ProductStatus.OFF_SHELF.getCode()));
        assertEquals(ErrorCode.INVALID_PRODUCT_STATE.getCode(), ex2.getCode());

        verify(productMapper, never()).updateById(any(Product.class));
    }

    @Test
    void testChangeStatusNotFoundRejected() {
        when(productMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.changeStatus(999L, ProductStatus.ON_SHELF.getCode()));
        assertEquals(ErrorCode.PRODUCT_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void testChangeStatusSuccess() {
        Product product = buildProduct(1L, 1L, 1L, 20, ProductStatus.OFF_SHELF.getCode());
        when(productMapper.selectById(1L)).thenReturn(product);

        ProductVO vo = productService.changeStatus(1L, ProductStatus.ON_SHELF.getCode());

        assertNotNull(vo);
        assertEquals(ProductStatus.ON_SHELF.getCode(), product.getStatus());
        verify(productMapper).updateById(product);
    }

    @Test
    void testDeleteOnShelfProductRejected() {
        Product onShelf = buildProduct(1L, 1L, 1L, 10, ProductStatus.ON_SHELF.getCode());
        when(productMapper.selectById(1L)).thenReturn(onShelf);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> productService.delete(1L));
        assertEquals(ErrorCode.INVALID_PRODUCT_STATE.getCode(), ex.getCode());
        verify(productMapper, never()).deleteById(any(Long.class));
    }

    @Test
    void testDeleteOffShelfProductAllowed() {
        Product offShelf = buildProduct(2L, 1L, 1L, 0, ProductStatus.OFF_SHELF.getCode());
        when(productMapper.selectById(2L)).thenReturn(offShelf);

        assertDoesNotThrow(() -> productService.delete(2L));
        verify(productMapper).deleteById(2L);
    }

    @Test
    void testPageAdminFillsCreatorNickname() {
        Product p1 = buildProduct(1L, 1L, 10L, 50, ProductStatus.ON_SHELF.getCode());
        Product p2 = buildProduct(2L, 1L, 20L, 30, ProductStatus.OFF_SHELF.getCode());

        when(productMapper.selectPage(any(), any())).thenAnswer(inv -> {
            Page<Product> page = inv.getArgument(0);
            page.setTotal(2L);
            page.setRecords(List.of(p1, p2));
            return page;
        });

        Map<Long, UserSimpleDTO> userMap = Map.of(
                10L, new UserSimpleDTO(10L, "admin", "系统管理员", "138****0001", "ADMIN", 1),
                20L, new UserSimpleDTO(20L, "ops", "商品运营", "138****0002", "ADMIN", 1)
        );
        when(userFeignClient.batchSimple(any())).thenReturn(Result.ok(userMap));

        PageResult<ProductAdminVO> result = productService.pageAdmin(new ProductQuery());

        assertEquals(2L, result.getTotal());
        assertEquals(2, result.getRecords().size());
        assertEquals("系统管理员", result.getRecords().get(0).getCreatorNickname());
        assertEquals("商品运营", result.getRecords().get(1).getCreatorNickname());
    }

    @Test
    void testPageAdminDegradesGracefullyWhenFeignThrows() {
        Product p1 = buildProduct(1L, 1L, 10L, 50, ProductStatus.ON_SHELF.getCode());

        when(productMapper.selectPage(any(), any())).thenAnswer(inv -> {
            Page<Product> page = inv.getArgument(0);
            page.setTotal(1L);
            page.setRecords(List.of(p1));
            return page;
        });
        when(userFeignClient.batchSimple(any())).thenThrow(new RuntimeException("cloudmall-user down"));

        PageResult<ProductAdminVO> result = assertDoesNotThrow(() -> productService.pageAdmin(new ProductQuery()));

        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getRecords().size());
        assertNull(result.getRecords().get(0).getCreatorNickname());
    }

    @Test
    void testPageAdminDegradesGracefullyWhenFeignReturnsNonSuccess() {
        Product p1 = buildProduct(1L, 1L, 10L, 50, ProductStatus.ON_SHELF.getCode());

        when(productMapper.selectPage(any(), any())).thenAnswer(inv -> {
            Page<Product> page = inv.getArgument(0);
            page.setTotal(1L);
            page.setRecords(List.of(p1));
            return page;
        });
        when(userFeignClient.batchSimple(any())).thenReturn(Result.fail(ErrorCode.SERVICE_UNAVAILABLE));

        PageResult<ProductAdminVO> result = assertDoesNotThrow(() -> productService.pageAdmin(new ProductQuery()));

        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getRecords().size());
        assertNull(result.getRecords().get(0).getCreatorNickname());
    }

    private Product buildProduct(Long id, Long categoryId, Long creatorId, Integer stock, Integer status) {
        LocalDateTime now = LocalDateTime.now();
        return new Product(id, categoryId, creatorId, "测试商品" + id, "副标题",
                new BigDecimal("199.00"), stock, 5, "https://example.com/p.png", status, "商品详情", now, now);
    }
}
