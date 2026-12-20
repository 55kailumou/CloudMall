package com.cloudmall.operation.vo;

import com.cloudmall.operation.entity.Coupon;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 优惠券视图对象（用户端含是否已领取标记）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CouponVO {

    private Long id;
    private String name;
    private BigDecimal thresholdAmount;
    private BigDecimal discountAmount;
    private Integer totalCount;
    private Integer remainingCount;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
    private Boolean received;

    public static CouponVO fromEntity(Coupon coupon) {
        if (coupon == null) {
            return null;
        }
        return new CouponVO(coupon.getId(), coupon.getName(), coupon.getThresholdAmount(), coupon.getDiscountAmount(),
                coupon.getTotalCount(), coupon.getRemainingCount(), coupon.getStartTime(), coupon.getEndTime(),
                coupon.getStatus(), null);
    }
}
