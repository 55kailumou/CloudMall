package com.cloudmall.product.service;

import com.cloudmall.product.dto.CategorySaveRequest;
import com.cloudmall.product.vo.CategoryVO;

import java.util.List;

/**
 * 商品分类业务接口
 */
public interface CategoryService {

    /**
     * 前台列出全部启用分类（按 sort_order 升序）
     */
    List<CategoryVO> listEnabled();

    /**
     * 后台列出全部分类（按 sort_order 升序）
     */
    List<CategoryVO> listAll();

    /**
     * 后台新增分类
     */
    CategoryVO create(CategorySaveRequest req);

    /**
     * 后台编辑分类
     */
    CategoryVO update(Long id, CategorySaveRequest req);

    /**
     * 后台启用或禁用分类
     */
    CategoryVO changeStatus(Long id, Integer status);

    /**
     * 后台删除分类（存在子分类或关联商品时禁止删除）
     */
    void delete(Long id);
}
