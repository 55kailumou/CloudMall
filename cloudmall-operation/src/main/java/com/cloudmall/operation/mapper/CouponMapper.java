package com.cloudmall.operation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudmall.operation.entity.Coupon;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 优惠券 Mapper
 */
@Mapper
public interface CouponMapper extends BaseMapper<Coupon> {

    /**
     * 原子扣减剩余数量，避免并发超领
     */
    int decreaseRemaining(@Param("couponId") Long couponId);

    /**
     * 原子归还剩余数量（取消已领未用的券时可选用）
     */
    int increaseRemaining(@Param("couponId") Long couponId);
}
