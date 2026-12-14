package com.cloudmall.product.service;

import com.cloudmall.common.dto.internal.CategorySalesDTO;
import com.cloudmall.common.dto.internal.ProductSimpleDTO;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.product.dto.ProductQuery;
import com.cloudmall.product.dto.ProductSaveRequest;
import com.cloudmall.product.vo.ProductAdminVO;
import com.cloudmall.product.vo.ProductVO;

import java.util.List;

/**
 * 商品业务接口
 */
public interface ProductService {

    /**
     * 前台分页检索上架商品
     */
    PageResult<ProductVO> searchOnShelf(ProductQuery query);

    /**
     * 前台获取上架商品详情
     */
    ProductVO getOnShelfDetail(Long id);

    /**
     * 后台分页查询商品（含 Feign 批量回填 creatorNickname 及降级容错）
     */
    PageResult<ProductAdminVO> pageAdmin(ProductQuery query);

    /**
     * 后台新增商品（默认下架）
     */
    ProductVO create(Long operatorId, ProductSaveRequest req);

    /**
     * 后台编辑商品
     */
    ProductVO update(Long operatorId, Long id, ProductSaveRequest req);

    /**
     * 后台变更商品上下架状态
     */
    ProductVO changeStatus(Long id, Integer status);

    /**
     * 后台删除商品（上架中禁止删除）
     */
    void delete(Long id);

    /**
     * 内部接口：按商品ID批量查询精简信息
     */
    List<ProductSimpleDTO> batchSimple(List<Long> productIds);

    /**
     * 内部接口：热门销量 TopN 商品
     */
    List<ProductSimpleDTO> topSales(int limit);

    /**
     * 内部接口：按分类汇总商品销量
     */
    List<CategorySalesDTO> categorySales();
}
