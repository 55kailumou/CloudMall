package com.cloudmall.operation.vo;

import com.cloudmall.operation.entity.Coupon;
import com.cloudmall.operation.entity.CouponRecord;
import com.cloudmall.operation.enums.CouponRecordStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 我的优惠券视图对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CouponRecordVO {

    private Long id;
    private Long couponId;
    private String couponName;
    private BigDecimal thresholdAmount;
    private BigDecimal discountAmount;
    private Integer status;
    private String statusDesc;
    private String orderNo;
    private LocalDateTime receiveTime;
    private LocalDateTime useTime;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    public static CouponRecordVO fromEntity(CouponRecord record, Coupon coupon) {
        CouponRecordVO vo = new CouponRecordVO();
        vo.setId(record.getId());
        vo.setCouponId(record.getCouponId());
        vo.setOrderNo(record.getOrderNo());
        vo.setReceiveTime(record.getReceiveTime());
        vo.setUseTime(record.getUseTime());
        vo.setStatus(record.getStatus());
        vo.setStatusDesc(CouponRecordStatus.descOf(record.getStatus()));
        if (coupon != null) {
            vo.setCouponName(coupon.getName());
            vo.setThresholdAmount(coupon.getThresholdAmount());
            vo.setDiscountAmount(coupon.getDiscountAmount());
            vo.setStartTime(coupon.getStartTime());
            vo.setEndTime(coupon.getEndTime());
        }
        return vo;
    }
}
