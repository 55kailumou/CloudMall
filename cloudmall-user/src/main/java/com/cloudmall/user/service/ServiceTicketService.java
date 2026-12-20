package com.cloudmall.user.service;

import com.cloudmall.common.result.PageResult;
import com.cloudmall.user.dto.TicketCreateRequest;
import com.cloudmall.user.vo.TicketVO;

/**
 * 客服与售后工单业务接口
 */
public interface ServiceTicketService {

    TicketVO createTicket(Long userId, TicketCreateRequest request);

    PageResult<TicketVO> pageMyTickets(Long userId, long pageNum, long pageSize, Integer status);

    TicketVO getTicketDetail(Long userId, boolean isAdmin, Long ticketId);

    TicketVO closeTicketByUser(Long userId, Long ticketId);

    PageResult<TicketVO> pageAdminTickets(long pageNum, long pageSize, Integer status, String type, String keyword);

    TicketVO acceptTicket(Long adminId, Long ticketId);

    TicketVO resolveTicket(Long adminId, Long ticketId, String replyContent);

    TicketVO closeTicketByAdmin(Long adminId, Long ticketId);
}
