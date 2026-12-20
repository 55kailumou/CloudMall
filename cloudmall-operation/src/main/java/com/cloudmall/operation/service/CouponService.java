package com.cloudmall.operation.service;

import com.cloudmall.common.result.PageResult;
import com.cloudmall.operation.dto.CouponCreateRequest;
import com.cloudmall.operation.vo.CouponRecordVO;
import com.cloudmall.operation.vo.CouponVO;

import java.math.BigDecimal;
import java.util.List;

/**
 * 优惠券服务
 */
public interface CouponService {

    /** 可领取的优惠券列表（含当前用户是否已领取标记） */
    List<CouponVO> listAvailableCoupons(Long userId);

    /** 领取优惠券 */
    CouponRecordVO receiveCoupon(Long userId, Long couponId);

    /** 我的优惠券 */
    List<CouponRecordVO> listMyCoupons(Long userId, Integer status);

    /** 当前用户可用优惠券数量 */
    long getAvailableCouponCount(Long userId);

    /** 核销优惠券，返回抵扣金额（供订单服务 Feign 调用） */
    BigDecimal useCoupon(Long recordId, Long userId, String orderNo, BigDecimal orderAmount);

    /** 返还优惠券（订单取消/下单补偿时调用） */
    void refundCoupon(Long recordId, String orderNo);

    /** 后台优惠券分页 */
    PageResult<CouponVO> pageAdminCoupons(long pageNum, long pageSize, Integer status, String keyword);

    /** 后台新增优惠券 */
    CouponVO createCoupon(CouponCreateRequest request);

    /** 后台启用/停用优惠券 */
    CouponVO updateCouponStatus(Long couponId, Integer status);

    /** 后台领取记录分页 */
    PageResult<CouponRecordVO> pageAdminRecords(long pageNum, long pageSize, Long userId, Long couponId, Integer status);
}
