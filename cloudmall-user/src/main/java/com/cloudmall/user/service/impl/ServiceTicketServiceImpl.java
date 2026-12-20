package com.cloudmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cloudmall.common.exception.BusinessException;
import com.cloudmall.common.exception.ErrorCode;
import com.cloudmall.common.result.PageResult;
import com.cloudmall.common.result.Result;
import com.cloudmall.user.dto.TicketCreateRequest;
import com.cloudmall.user.entity.ServiceTicket;
import com.cloudmall.user.entity.User;
import com.cloudmall.user.enums.TicketStatus;
import com.cloudmall.user.feign.OrderFeignClient;
import com.cloudmall.user.mapper.ServiceTicketMapper;
import com.cloudmall.user.mapper.UserMapper;
import com.cloudmall.user.service.ServiceTicketService;
import com.cloudmall.user.vo.TicketVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 客服与售后工单业务实现（含状态机流转与 Feign 订单归属校验）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ServiceTicketServiceImpl implements ServiceTicketService {

    private static final Set<String> ALLOWED_TYPES = Set.of("咨询", "退换货", "投诉");
    private static final DateTimeFormatter NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ServiceTicketMapper serviceTicketMapper;
    private final UserMapper userMapper;
    private final OrderFeignClient orderFeignClient;

    @Override
    public TicketVO createTicket(Long userId, TicketCreateRequest request) {
        String type = request.getType().trim();
        if (!ALLOWED_TYPES.contains(type)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "工单类型仅支持：咨询、退换货、投诉");
        }

        String orderNo = StringUtils.hasText(request.getOrderNo()) ? request.getOrderNo().trim() : null;
        if (orderNo != null) {
            verifyOrderOwnership(orderNo, userId);
        }

        LocalDateTime now = LocalDateTime.now();
        ServiceTicket ticket = new ServiceTicket();
        ticket.setTicketNo(generateTicketNo(now));
        ticket.setUserId(userId);
        ticket.setOrderNo(orderNo);
        ticket.setType(type);
        ticket.setTitle(request.getTitle().trim());
        ticket.setContent(request.getContent().trim());
        ticket.setStatus(TicketStatus.PENDING.getCode());
        ticket.setCreateTime(now);
        ticket.setUpdateTime(now);

        serviceTicketMapper.insert(ticket);
        return toVO(ticket);
    }

    @Override
    public PageResult<TicketVO> pageMyTickets(Long userId, long pageNum, long pageSize, Integer status) {
        Page<ServiceTicket> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<ServiceTicket> wrapper = new LambdaQueryWrapper<ServiceTicket>()
                .eq(ServiceTicket::getUserId, userId);
        if (status != null) {
            wrapper.eq(ServiceTicket::getStatus, status);
        }
        wrapper.orderByDesc(ServiceTicket::getId);

        Page<ServiceTicket> resultPage = serviceTicketMapper.selectPage(page, wrapper);
        return PageResult.of(resultPage.getTotal(), resultPage.getCurrent(), resultPage.getSize(),
                toVOList(resultPage.getRecords()));
    }

    @Override
    public TicketVO getTicketDetail(Long userId, boolean isAdmin, Long ticketId) {
        ServiceTicket ticket = requireTicket(ticketId);
        if (!isAdmin && !userId.equals(ticket.getUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权查看他人客服工单");
        }
        return toVO(ticket);
    }

    @Override
    public TicketVO closeTicketByUser(Long userId, Long ticketId) {
        ServiceTicket ticket = requireTicket(ticketId);
        if (!userId.equals(ticket.getUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权关闭他人客服工单");
        }
        TicketStatus.validateTransition(ticket.getStatus(), TicketStatus.CLOSED);
        ticket.setStatus(TicketStatus.CLOSED.getCode());
        ticket.setUpdateTime(LocalDateTime.now());
        serviceTicketMapper.updateById(ticket);
        return toVO(ticket);
    }

    @Override
    public PageResult<TicketVO> pageAdminTickets(long pageNum, long pageSize, Integer status, String type, String keyword) {
        Page<ServiceTicket> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<ServiceTicket> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(ServiceTicket::getStatus, status);
        }
        if (StringUtils.hasText(type)) {
            wrapper.eq(ServiceTicket::getType, type.trim());
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(ServiceTicket::getTicketNo, kw)
                    .or().like(ServiceTicket::getTitle, kw)
                    .or().like(ServiceTicket::getOrderNo, kw));
        }
        wrapper.orderByDesc(ServiceTicket::getId);

        Page<ServiceTicket> resultPage = serviceTicketMapper.selectPage(page, wrapper);
        return PageResult.of(resultPage.getTotal(), resultPage.getCurrent(), resultPage.getSize(),
                toVOList(resultPage.getRecords()));
    }

    @Override
    public TicketVO acceptTicket(Long adminId, Long ticketId) {
        ServiceTicket ticket = requireTicket(ticketId);
        TicketStatus.validateTransition(ticket.getStatus(), TicketStatus.PROCESSING);
        ticket.setStatus(TicketStatus.PROCESSING.getCode());
        ticket.setHandlerId(adminId);
        ticket.setUpdateTime(LocalDateTime.now());
        serviceTicketMapper.updateById(ticket);
        return toVO(ticket);
    }

    @Override
    public TicketVO resolveTicket(Long adminId, Long ticketId, String replyContent) {
        ServiceTicket ticket = requireTicket(ticketId);
        TicketStatus.validateTransition(ticket.getStatus(), TicketStatus.RESOLVED);
        ticket.setStatus(TicketStatus.RESOLVED.getCode());
        ticket.setReplyContent(replyContent.trim());
        ticket.setHandlerId(adminId);
        ticket.setUpdateTime(LocalDateTime.now());
        serviceTicketMapper.updateById(ticket);
        return toVO(ticket);
    }

    @Override
    public TicketVO closeTicketByAdmin(Long adminId, Long ticketId) {
        ServiceTicket ticket = requireTicket(ticketId);
        TicketStatus.validateTransition(ticket.getStatus(), TicketStatus.CLOSED);
        ticket.setStatus(TicketStatus.CLOSED.getCode());
        ticket.setHandlerId(adminId);
        ticket.setUpdateTime(LocalDateTime.now());
        serviceTicketMapper.updateById(ticket);
        return toVO(ticket);
    }

    private void verifyOrderOwnership(String orderNo, Long userId) {
        try {
            Result<Boolean> result = orderFeignClient.checkOrderOwner(orderNo, userId);
            if (result != null && result.getCode() == ErrorCode.SUCCESS.getCode() && result.getData() != null) {
                if (Boolean.FALSE.equals(result.getData())) {
                    throw new BusinessException(ErrorCode.FORBIDDEN, "关联订单不存在或不属于当前用户");
                }
            } else {
                log.warn("校验工单关联订单归属返回异常结果，已降级放行: orderNo={}, userId={}, result={}",
                        orderNo, userId, result);
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("调用 cloudmall-order 校验订单归属失败，已降级放行: orderNo={}, userId={}, err={}",
                    orderNo, userId, ex.getMessage());
        }
    }

    private ServiceTicket requireTicket(Long ticketId) {
        ServiceTicket ticket = serviceTicketMapper.selectById(ticketId);
        if (ticket == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "工单不存在");
        }
        return ticket;
    }

    private TicketVO toVO(ServiceTicket ticket) {
        List<TicketVO> list = toVOList(List.of(ticket));
        return list.get(0);
    }

    private List<TicketVO> toVOList(List<ServiceTicket> tickets) {
        if (tickets == null || tickets.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> userIds = tickets.stream()
                .flatMap(t -> Stream.of(t.getUserId(), t.getHandlerId()))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, User> userMap = userIds.isEmpty()
                ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));

        return tickets.stream().map(t -> {
            User submitter = userMap.get(t.getUserId());
            User handler = t.getHandlerId() == null ? null : userMap.get(t.getHandlerId());
            return TicketVO.fromEntity(
                    t,
                    submitter == null ? null : submitter.getUsername(),
                    handler == null ? null : handler.getNickname()
            );
        }).toList();
    }

    private String generateTicketNo(LocalDateTime now) {
        int rand = ThreadLocalRandom.current().nextInt(10000);
        return "TK" + now.format(NO_FORMATTER) + String.format("%04d", rand);
    }
}
