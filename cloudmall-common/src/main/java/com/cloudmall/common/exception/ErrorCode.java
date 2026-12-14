package com.cloudmall.common.exception;

import lombok.Getter;

/**
 * 统一业务与系统错误码
 */
@Getter
public enum ErrorCode {

    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问该资源"),
    NOT_FOUND(404, "目标资源不存在"),
    INTERNAL_ERROR(500, "系统内部异常"),

    // 用户与客服模块 1xxx
    USER_ALREADY_EXISTS(1001, "用户名已存在"),
    INVALID_CREDENTIALS(1002, "用户名或密码错误"),
    USER_DISABLED(1003, "账号已被禁用"),
    ADDRESS_NOT_FOUND(1004, "收货地址不存在"),
    INVALID_TICKET_STATE(1005, "非法的工单状态流转"),

    // 商品与库存模块 2xxx
    PRODUCT_NOT_FOUND(2001, "商品不存在"),
    PRODUCT_OFF_SHELF(2002, "商品已下架"),
    INSUFFICIENT_STOCK(2003, "商品库存不足"),
    INVALID_PRODUCT_STATE(2004, "非法的商品状态操作"),

    // 订单模块 3xxx
    INVALID_ORDER_STATE(3001, "非法的订单状态流转"),

    // 营销与运营模块 4xxx
    COUPON_UNAVAILABLE(4001, "优惠券不可用或已失效"),

    // 跨服务调用异常 5xxx
    SERVICE_UNAVAILABLE(5003, "下游服务暂不可用，请稍后重试");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
