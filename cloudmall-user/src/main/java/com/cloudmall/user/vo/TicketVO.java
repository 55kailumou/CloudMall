package com.cloudmall.user.vo;

import com.cloudmall.user.entity.ServiceTicket;
import com.cloudmall.user.enums.TicketStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 客服工单视图对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TicketVO {

    private Long id;
    private String ticketNo;
    private Long userId;
    private String username;
    private String orderNo;
    private String type;
    private String title;
    private String content;
    private Integer status;
    private String statusDesc;
    private String replyContent;
    private Long handlerId;
    private String handlerNickname;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public static TicketVO fromEntity(ServiceTicket ticket, String username, String handlerNickname) {
        if (ticket == null) {
            return null;
        }
        String desc = TicketStatus.fromCode(ticket.getStatus()).getDesc();
        return new TicketVO(
                ticket.getId(),
                ticket.getTicketNo(),
                ticket.getUserId(),
                username,
                ticket.getOrderNo(),
                ticket.getType(),
                ticket.getTitle(),
                ticket.getContent(),
                ticket.getStatus(),
                desc,
                ticket.getReplyContent(),
                ticket.getHandlerId(),
                handlerNickname,
                ticket.getCreateTime(),
                ticket.getUpdateTime()
        );
    }
}
