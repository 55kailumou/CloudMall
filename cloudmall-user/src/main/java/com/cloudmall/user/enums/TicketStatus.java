package com.cloudmall.user.enums;

import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import lombok.Getter;

/**
 * 客服工单状态枚举与状态机流转校验
 * 允许路径：PENDING(0) -> PROCESSING(1) -> RESOLVED(2) -> CLOSED(3)
 */
@Getter
public enum TicketStatus {

    PENDING(0, "待处理"),
    PROCESSING(1, "处理中"),
    RESOLVED(2, "已解决"),
    CLOSED(3, "已关闭");

    private final int code;
    private final String desc;

    TicketStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static TicketStatus fromCode(Integer code) {
        if (code == null) {
            throw new BusinessException(ErrorCode.INVALID_TICKET_STATE, "工单状态不能为空");
        }
        for (TicketStatus value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        throw new BusinessException(ErrorCode.INVALID_TICKET_STATE, "未知工单状态: " + code);
    }

    public boolean canTransitionTo(TicketStatus target) {
        if (target == null) {
            return false;
        }
        return switch (this) {
            case PENDING -> target == PROCESSING;
            case PROCESSING -> target == RESOLVED;
            case RESOLVED -> target == CLOSED;
            case CLOSED -> false;
        };
    }

    public static void validateTransition(Integer currentCode, TicketStatus target) {
        TicketStatus current = fromCode(currentCode);
        if (!current.canTransitionTo(target)) {
            throw new BusinessException(
                    ErrorCode.INVALID_TICKET_STATE,
                    String.format("工单状态不允许从 [%s] 流转为 [%s]", current.getDesc(), target.getDesc())
            );
        }
    }
}
