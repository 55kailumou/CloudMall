package com.cloudmall.operation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cloudmall.operation.entity.CouponRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 优惠券领取记录 Mapper
 */
@Mapper
public interface CouponRecordMapper extends BaseMapper<CouponRecord> {

    /**
     * 统计用户当前可用（未使用且券在有效期内）的优惠券数量
     */
    long countAvailableByUser(@Param("userId") Long userId);
}
