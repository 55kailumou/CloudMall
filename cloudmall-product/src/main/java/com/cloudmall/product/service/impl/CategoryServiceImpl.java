package com.cloudmall.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.product.dto.CategorySaveRequest;
import com.cloudmall.product.entity.Category;
import com.cloudmall.product.entity.Product;
import com.cloudmall.product.mapper.CategoryMapper;
import com.cloudmall.product.mapper.ProductMapper;
import com.cloudmall.product.service.CategoryService;
import com.cloudmall.product.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 商品分类业务实现
 */
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final ProductMapper productMapper;

    @Override
    public List<CategoryVO> listEnabled() {
        List<Category> categories = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(Category::getStatus, 1)
                .orderByAsc(Category::getSortOrder)
                .orderByAsc(Category::getId));
        return categories.stream().map(CategoryVO::fromEntity).toList();
    }

    @Override
    public List<CategoryVO> listAll() {
        List<Category> categories = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getSortOrder)
                .orderByAsc(Category::getId));
        return categories.stream().map(CategoryVO::fromEntity).toList();
    }

    @Override
    public CategoryVO create(CategorySaveRequest req) {
        String name = req.getName().trim();
        Long parentId = req.getParentId() == null ? 0L : req.getParentId();
        Integer sortOrder = req.getSortOrder() == null ? 0 : req.getSortOrder();

        validateParentExists(parentId);
        validateDuplicateName(name, parentId, null);

        Category category = new Category();
        category.setName(name);
        category.setParentId(parentId);
        category.setSortOrder(sortOrder);
        category.setStatus(1);

        categoryMapper.insert(category);
        return CategoryVO.fromEntity(category);
    }

    @Override
    public CategoryVO update(Long id, CategorySaveRequest req) {
        Category category = requireCategory(id);
        String name = req.getName().trim();
        Long parentId = req.getParentId() == null ? 0L : req.getParentId();
        Integer sortOrder = req.getSortOrder() == null ? 0 : req.getSortOrder();

        if (id.equals(parentId)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "父分类不能设置为自身");
        }
        validateParentExists(parentId);
        validateDuplicateName(name, parentId, id);

        category.setName(name);
        category.setParentId(parentId);
        category.setSortOrder(sortOrder);

        categoryMapper.updateById(category);
        return CategoryVO.fromEntity(category);
    }

    @Override
    public CategoryVO changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "分类状态只能为0或1");
        }
        Category category = requireCategory(id);
        category.setStatus(status);
        categoryMapper.updateById(category);
        return CategoryVO.fromEntity(category);
    }

    @Override
    public void delete(Long id) {
        requireCategory(id);

        Long childCount = categoryMapper.selectCount(new LambdaQueryWrapper<Category>()
                .eq(Category::getParentId, id));
        if (childCount != null && childCount > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该分类下存在子分类，禁止删除");
        }

        Long productCount = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getCategoryId, id));
        if (productCount != null && productCount > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该分类下存在关联商品，禁止删除");
        }

        categoryMapper.deleteById(id);
    }

    private Category requireCategory(Long id) {
        if (id == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "商品分类不存在");
        }
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "商品分类不存在");
        }
        return category;
    }

    private void validateParentExists(Long parentId) {
        if (parentId > 0) {
            Category parent = categoryMapper.selectById(parentId);
            if (parent == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "指定的父分类不存在");
            }
        }
    }

    private void validateDuplicateName(String name, Long parentId, Long excludeId) {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<Category>()
                .eq(Category::getParentId, parentId)
                .eq(Category::getName, name);
        if (excludeId != null) {
            wrapper.ne(Category::getId, excludeId);
        }
        Long count = categoryMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "同级分类名称已存在");
        }
    }
}
