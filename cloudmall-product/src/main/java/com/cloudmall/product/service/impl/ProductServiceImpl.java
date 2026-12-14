package com.cloudmall.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudmall.common.dto.internal.CategorySalesDTO;
import com.cloudmall.common.dto.internal.ProductSimpleDTO;
import com.cloudmall.common.dto.internal.UserSimpleDTO;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.common.result.Result;
import com.cloudmall.product.dto.ProductQuery;
import com.cloudmall.product.dto.ProductSaveRequest;
import com.cloudmall.product.entity.Category;
import com.cloudmall.product.entity.Product;
import com.cloudmall.product.enums.ProductStatus;
import com.cloudmall.product.feign.UserFeignClient;
import com.cloudmall.product.mapper.CategoryMapper;
import com.cloudmall.product.mapper.ProductMapper;
import com.cloudmall.product.service.ProductService;
import com.cloudmall.product.vo.ProductAdminVO;
import com.cloudmall.product.vo.ProductVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * 商品业务实现（含前台多条件检索、后台管理及 Feign 昵称回填降级）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final UserFeignClient userFeignClient;

    @Override
    public PageResult<ProductVO> searchOnShelf(ProductQuery query) {
        ProductQuery q = query == null ? new ProductQuery() : query;
        long pageNum = normalizePageNum(q.getPageNum());
        long pageSize = normalizePageSize(q.getPageSize());

        LambdaQueryWrapper<Product> wrapper = buildCommonWrapper(q);
        wrapper.eq(Product::getStatus, ProductStatus.ON_SHELF.getCode());
        applySort(wrapper, q.getSort());

        Page<Product> resultPage = productMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<Product> products = resultPage.getRecords() == null ? Collections.emptyList() : resultPage.getRecords();
        Map<Long, String> categoryNameMap = loadCategoryNameMap(products);

        List<ProductVO> records = products.stream()
                .map(p -> ProductVO.fromEntity(p, categoryNameMap.get(p.getCategoryId())))
                .toList();
        return PageResult.of(resultPage.getTotal(), resultPage.getCurrent(), resultPage.getSize(), records);
    }

    @Override
    public ProductVO getOnShelfDetail(Long id) {
        Product product = requireProduct(id);
        if (!Integer.valueOf(ProductStatus.ON_SHELF.getCode()).equals(product.getStatus())) {
            throw new BusinessException(ErrorCode.PRODUCT_OFF_SHELF);
        }
        return ProductVO.fromEntity(product, findCategoryName(product.getCategoryId()));
    }

    @Override
    public PageResult<ProductAdminVO> pageAdmin(ProductQuery query) {
        ProductQuery q = query == null ? new ProductQuery() : query;
        long pageNum = normalizePageNum(q.getPageNum());
        long pageSize = normalizePageSize(q.getPageSize());

        LambdaQueryWrapper<Product> wrapper = buildCommonWrapper(q);
        if (q.getStatus() != null) {
            wrapper.eq(Product::getStatus, q.getStatus());
        }
        applySort(wrapper, q.getSort());

        Page<Product> resultPage = productMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<Product> products = resultPage.getRecords() == null ? Collections.emptyList() : resultPage.getRecords();
        if (products.isEmpty()) {
            return PageResult.of(resultPage.getTotal(), resultPage.getCurrent(), resultPage.getSize(), Collections.emptyList());
        }

        Map<Long, String> categoryNameMap = loadCategoryNameMap(products);
        Map<Long, String> creatorNicknameMap = loadCreatorNicknameMapWithFallback(products);

        List<ProductAdminVO> records = products.stream()
                .map(p -> ProductAdminVO.fromEntity(
                        p,
                        categoryNameMap.get(p.getCategoryId()),
                        creatorNicknameMap.get(p.getCreatorId())
                ))
                .toList();
        return PageResult.of(resultPage.getTotal(), resultPage.getCurrent(), resultPage.getSize(), records);
    }

    @Override
    public ProductVO create(Long operatorId, ProductSaveRequest req) {
        Category category = requireCategory(req.getCategoryId());
        LocalDateTime now = LocalDateTime.now();

        Product product = new Product();
        product.setCategoryId(req.getCategoryId());
        product.setCreatorId(operatorId != null ? operatorId : 1L);
        product.setName(req.getName().trim());
        product.setSubtitle(StringUtils.hasText(req.getSubtitle()) ? req.getSubtitle().trim() : null);
        product.setPrice(req.getPrice());
        product.setStock(req.getStock() == null ? 0 : req.getStock());
        product.setSales(0);
        product.setImageUrl(StringUtils.hasText(req.getImageUrl()) ? req.getImageUrl().trim() : null);
        product.setStatus(ProductStatus.OFF_SHELF.getCode());
        product.setDescription(req.getDescription());
        product.setCreateTime(now);
        product.setUpdateTime(now);

        productMapper.insert(product);
        return ProductVO.fromEntity(product, category.getName());
    }

    @Override
    public ProductVO update(Long operatorId, Long id, ProductSaveRequest req) {
        Product product = requireProduct(id);
        Category category = requireCategory(req.getCategoryId());

        product.setCategoryId(req.getCategoryId());
        if (product.getCreatorId() == null && operatorId != null) {
            product.setCreatorId(operatorId);
        }
        product.setName(req.getName().trim());
        product.setSubtitle(StringUtils.hasText(req.getSubtitle()) ? req.getSubtitle().trim() : null);
        product.setPrice(req.getPrice());
        product.setStock(req.getStock() == null ? 0 : req.getStock());
        product.setImageUrl(StringUtils.hasText(req.getImageUrl()) ? req.getImageUrl().trim() : null);
        product.setDescription(req.getDescription());
        product.setUpdateTime(LocalDateTime.now());

        productMapper.updateById(product);
        return ProductVO.fromEntity(product, category.getName());
    }

    @Override
    public ProductVO changeStatus(Long id, Integer status) {
        ProductStatus target = ProductStatus.fromCode(status);
        Product product = requireProduct(id);

        if (Integer.valueOf(target.getCode()).equals(product.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_PRODUCT_STATE, "商品当前已处于" + target.getDesc() + "状态");
        }
        if (target == ProductStatus.ON_SHELF && (product.getStock() == null || product.getStock() <= 0)) {
            throw new BusinessException(ErrorCode.INVALID_PRODUCT_STATE, "商品库存为0，禁止上架");
        }

        product.setStatus(target.getCode());
        product.setUpdateTime(LocalDateTime.now());
        productMapper.updateById(product);
        return ProductVO.fromEntity(product, findCategoryName(product.getCategoryId()));
    }

    @Override
    public void delete(Long id) {
        Product product = requireProduct(id);
        if (Integer.valueOf(ProductStatus.ON_SHELF.getCode()).equals(product.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_PRODUCT_STATE, "上架中的商品禁止删除，请先下架");
        }
        productMapper.deleteById(id);
    }

    @Override
    public List<ProductSimpleDTO> batchSimple(List<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> distinctIds = productIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (distinctIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Product> products = productMapper.selectBatchIds(distinctIds);
        if (products == null || products.isEmpty()) {
            return Collections.emptyList();
        }
        return toSimpleDTOList(products);
    }

    @Override
    public List<ProductSimpleDTO> topSales(int limit) {
        int safeLimit = limit <= 0 ? 5 : Math.min(limit, 50);
        List<Product> products = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .orderByDesc(Product::getSales)
                .orderByAsc(Product::getId)
                .last("LIMIT " + safeLimit));
        if (products == null || products.isEmpty()) {
            return Collections.emptyList();
        }
        return toSimpleDTOList(products);
    }

    @Override
    public List<CategorySalesDTO> categorySales() {
        List<CategorySalesDTO> list = productMapper.selectCategorySales();
        return list == null ? Collections.emptyList() : list;
    }

    private LambdaQueryWrapper<Product> buildCommonWrapper(ProductQuery q) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        if (q.getCategoryId() != null) {
            wrapper.eq(Product::getCategoryId, q.getCategoryId());
        }
        if (StringUtils.hasText(q.getKeyword())) {
            String kw = q.getKeyword().trim();
            wrapper.and(w -> w.like(Product::getName, kw)
                    .or().like(Product::getSubtitle, kw));
        }
        if (q.getMinPrice() != null) {
            wrapper.ge(Product::getPrice, q.getMinPrice());
        }
        if (q.getMaxPrice() != null) {
            wrapper.le(Product::getPrice, q.getMaxPrice());
        }
        return wrapper;
    }

    private void applySort(LambdaQueryWrapper<Product> wrapper, String sort) {
        String key = sort == null ? "default" : sort.trim().toLowerCase(Locale.ROOT);
        switch (key) {
            case "sales" -> wrapper.orderByDesc(Product::getSales).orderByDesc(Product::getId);
            case "price_asc" -> wrapper.orderByAsc(Product::getPrice).orderByDesc(Product::getId);
            case "price_desc" -> wrapper.orderByDesc(Product::getPrice).orderByDesc(Product::getId);
            default -> wrapper.orderByDesc(Product::getId);
        }
    }

    private List<ProductSimpleDTO> toSimpleDTOList(List<Product> products) {
        Map<Long, String> categoryNameMap = loadCategoryNameMap(products);
        return products.stream()
                .map(p -> new ProductSimpleDTO(
                        p.getId(),
                        p.getCategoryId(),
                        categoryNameMap.get(p.getCategoryId()),
                        p.getName(),
                        p.getPrice(),
                        p.getStock(),
                        p.getSales(),
                        p.getImageUrl(),
                        p.getStatus()
                ))
                .toList();
    }

    private Map<Long, String> loadCategoryNameMap(List<Product> products) {
        List<Long> categoryIds = products.stream()
                .map(Product::getCategoryId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (categoryIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Category> categories = categoryMapper.selectBatchIds(categoryIds);
        if (categories == null || categories.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> map = new HashMap<>(categories.size());
        for (Category c : categories) {
            if (c != null && c.getId() != null) {
                map.put(c.getId(), c.getName());
            }
        }
        return map;
    }

    private Map<Long, String> loadCreatorNicknameMapWithFallback(List<Product> products) {
        List<Long> creatorIds = products.stream()
                .map(Product::getCreatorId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (creatorIds.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            Result<Map<Long, UserSimpleDTO>> result = userFeignClient.batchSimple(creatorIds);
            if (result != null && result.getCode() == ErrorCode.SUCCESS.getCode() && result.getData() != null) {
                Map<Long, String> map = new HashMap<>(result.getData().size());
                for (Map.Entry<Long, UserSimpleDTO> entry : result.getData().entrySet()) {
                    if (entry.getKey() != null && entry.getValue() != null) {
                        map.put(entry.getKey(), entry.getValue().getNickname());
                    }
                }
                return map;
            }
            log.warn("后台商品列表调用 cloudmall-user 批量查询创建人返回异常结果，creatorNickname 降级为 null: creatorIds={}, result={}",
                    creatorIds, result);
        } catch (Exception ex) {
            log.warn("后台商品列表调用 cloudmall-user 失败，creatorNickname 降级为 null: creatorIds={}, err={}",
                    creatorIds, ex.getMessage());
        }
        return Collections.emptyMap();
    }

    private Product requireProduct(Long id) {
        if (id == null) {
            throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        return product;
    }

    private Category requireCategory(Long categoryId) {
        if (categoryId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "商品分类不能为空");
        }
        Category category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "商品分类不存在");
        }
        return category;
    }

    private String findCategoryName(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        Category category = categoryMapper.selectById(categoryId);
        return category == null ? null : category.getName();
    }

    private long normalizePageNum(long pageNum) {
        return pageNum < 1 ? 1L : pageNum;
    }

    private long normalizePageSize(long pageSize) {
        if (pageSize < 1) {
            return 10L;
        }
        return Math.min(pageSize, 100L);
    }
}
