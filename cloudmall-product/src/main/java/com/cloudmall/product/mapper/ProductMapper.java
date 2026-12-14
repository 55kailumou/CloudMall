package com.cloudmall.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudmall.common.dto.internal.CategorySalesDTO;
import com.cloudmall.product.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品与库存 Mapper
 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    /**
     * 原子条件扣减库存并累加销量（防超卖）
     */
    int deductStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    /**
     * 补偿回滚库存并扣减销量（销量不低于 0）
     */
    int rollbackStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    /**
     * 按分类汇总销量（用于运营大屏饼图）
     */
    List<CategorySalesDTO> selectCategorySales();
}
