package com.cloudmall.order.enums;

import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import lombok.Getter;

import java.util.Set;

/**
 * 订单状态枚举与状态机校验。
 *
 * <p>合法流转：待支付(0) -> 已支付(1) -> 已发货(2) -> 已完成(3)；
 * 待支付(0) -> 已取消(4)（用户主动取消或 Quartz 超时关单）。其余跳转一律拒绝。</p>
 */
@Getter
public enum OrderStatus {

    UNPAID(0, "待支付", Set.of(1, 4)),
    PAID(1, "已支付待发货", Set.of(2)),
    SHIPPED(2, "已发货", Set.of(3)),
    COMPLETED(3, "已完成", Set.of()),
    CANCELED(4, "已取消", Set.of());

    private final int code;
    private final String desc;
    private final Set<Integer> allowedTargets;

    OrderStatus(int code, String desc, Set<Integer> allowedTargets) {
        this.code = code;
        this.desc = desc;
        this.allowedTargets = allowedTargets;
    }

    public static OrderStatus of(Integer code) {
        if (code == null) {
            throw new BusinessException(ErrorCode.INVALID_ORDER_STATE, "订单状态不能为空");
        }
        for (OrderStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new BusinessException(ErrorCode.INVALID_ORDER_STATE, "未知订单状态：" + code);
    }

    /**
     * 校验状态机流转是否合法，非法时抛出 INVALID_ORDER_STATE。
     */
    public void assertCanTransitTo(OrderStatus target) {
        if (target == null || !allowedTargets.contains(target.getCode())) {
            throw new BusinessException(ErrorCode.INVALID_ORDER_STATE,
                    String.format("订单状态不允许从「%s」流转到「%s」", this.desc, target == null ? "null" : target.desc));
        }
    }
}
