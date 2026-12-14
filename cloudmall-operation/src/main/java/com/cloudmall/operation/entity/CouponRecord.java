package com.cloudmall.operation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 优惠券领取记录实体（cloudmall_operation.t_coupon_record）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_coupon_record")
public class CouponRecord {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long couponId;
    private Long userId;
    private String orderNo;
    private Integer status;
    private LocalDateTime receiveTime;
    private LocalDateTime useTime;
}
